package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.ImportReport.IgnoredHymn;
import com.adbelem43.harpa.importer.normalize.HymnNormalizer;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.normalize.Rejection;
import com.adbelem43.harpa.importer.source.HymnSourceReader;
import com.adbelem43.harpa.importer.source.SourceHymn;
import com.adbelem43.harpa.importer.source.SourceReadException;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.repository.HymnRepository;
import com.adbelem43.harpa.repository.HymnWriteRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.Set;
import java.util.TreeSet;

/**
 * Importa hinos de uma fonte: lê e normaliza tudo antes de abrir a transação (DT-03); grava só hinos novos ou
 * alterados e remove os que não foram importados, tudo em uma única transação (DT-05 da 004, DT-02 da 007).
 * Falhas esperadas voltam como relatório com {@code success=false}. Nem o log nem o relatório levam o conteúdo dos
 * hinos (DT-09).
 */
@Service
public class HymnImportService {

    private static final Logger log = LoggerFactory.getLogger(HymnImportService.class);

    private final HymnRepository hymnRepository;
    private final HymnWriteRepository writeRepository;
    private final TransactionTemplate transactionTemplate;

    public HymnImportService(HymnRepository hymnRepository, HymnWriteRepository writeRepository,
                             PlatformTransactionManager transactionManager) {
        this.hymnRepository = hymnRepository;
        this.writeRepository = writeRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public ImportReport importFile(Path file, HymnSourceReader reader, Path baselineFile) {
        OffsetDateTime now = OffsetDateTime.now();
        String fileName = String.valueOf(file);
        long size = 0;
        String sha256 = "";
        try {
            if (file != null && Files.isRegularFile(file)) {
                byte[] bytes = Files.readAllBytes(file);
                size = bytes.length;
                sha256 = HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            }
        } catch (IOException | NoSuchAlgorithmException e) {
            return ImportReport.failure(now, fileName, 0, "", "não foi possível ler o arquivo: " + e.getMessage(),
                    0, List.of());
        }

        List<SourceHymn> sourceHymns;
        Map<Integer, Structure> baseline;
        try {
            sourceHymns = reader.read(file);
            baseline = StructureBaseline.read(baselineFile);
        } catch (SourceReadException e) {
            log.error("Falha ao ler a fonte", e);
            return ImportReport.failure(now, fileName, size, sha256, e.getMessage(), 0, List.of());
        }

        List<IgnoredHymn> ignored = new ArrayList<>();
        List<NormalizedHymn> valid = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (SourceHymn source : sourceHymns) {
            if (source.number() != null && !seen.add(source.number())) {
                ignored.add(new IgnoredHymn(source.number(), "número repetido no arquivo (vale a primeira ocorrência)"));
                continue;
            }
            switch (HymnNormalizer.normalize(source)) {
                case NormalizedHymn normalized -> valid.add(normalized);
                case Rejection rejection -> ignored.add(new IgnoredHymn(rejection.number(), rejection.reason()));
            }
        }

        if (valid.isEmpty()) {
            return ImportReport.failure(now, fileName, size, sha256, "nenhum hino válido no arquivo",
                    sourceHymns.size(), ignored);
        }

        try {
            final long fileSize = size;
            final String fileHash = sha256;
            return transactionTemplate.execute(status ->
                    persist(now, fileName, fileSize, fileHash, sourceHymns.size(), valid, ignored, baseline));
        } catch (RuntimeException e) {
            // só a classe e o SQLState: o detalhe do banco pode trazer o conteúdo da linha
            String sqlState = sqlState(e);
            log.error("Falha ao gravar; nada foi gravado ({}, SQLState {})", e.getClass().getName(), sqlState);
            return ImportReport.failure(now, fileName, size, sha256,
                    "erro ao gravar no banco de dados (SQLState " + sqlState + ")", sourceHymns.size(), ignored);
        }
    }

    private ImportReport persist(OffsetDateTime now, String fileName, long size, String sha256, int read,
                                 List<NormalizedHymn> valid, List<IgnoredHymn> ignored,
                                 Map<Integer, Structure> baseline) {
        List<Integer> created = new ArrayList<>();
        List<Integer> updated = new ArrayList<>();
        int unchanged = 0;
        Set<Integer> importedNumbers = new TreeSet<>();

        for (NormalizedHymn normalized : valid) {
            Hymn hymn = normalized.hymn();
            importedNumbers.add(hymn.number());
            Optional<Hymn> current = hymnRepository.findByNumber(hymn.number());
            if (current.isEmpty()) {
                writeRepository.save(hymn);
                created.add(hymn.number());
            } else if (current.get().equals(hymn)) {
                unchanged++;
            } else {
                writeRepository.save(hymn);
                updated.add(hymn.number());
            }
        }

        Map<Integer, String> reasons = ignored.stream()
                .filter(i -> i.number() != null)
                .collect(Collectors.toMap(IgnoredHymn::number, IgnoredHymn::reason, (first, second) -> first));
        List<IgnoredHymn> removed = writeRepository.deleteAllExcept(importedNumbers).stream()
                .map(n -> new IgnoredHymn(n, reasons.getOrDefault(n, "não está na fonte")))
                .toList();

        List<Hymn> imported = valid.stream().map(NormalizedHymn::hymn).toList();
        return new ImportReport(now, fileName, size, sha256, true, null, read, valid.size(), created, updated,
                unchanged, ignored, removed, StructureComparison.compare(baseline, imported),
                writeRepository.countHymns(), writeRepository.countBlocks(), valid);
    }

    private static String sqlState(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && sql.getSQLState() != null) {
                return sql.getSQLState();
            }
        }
        return "indisponível";
    }
}
