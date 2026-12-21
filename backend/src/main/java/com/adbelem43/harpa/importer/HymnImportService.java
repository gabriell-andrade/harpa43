package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.ImportReport.IgnoredHymn;
import com.adbelem43.harpa.importer.ImportReport.CorrectionsInfo;
import com.adbelem43.harpa.importer.ImportReport.UpdatedHymn;
import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.CorrectionsFile;
import com.adbelem43.harpa.importer.correction.CorrectionsFileException;
import com.adbelem43.harpa.importer.normalize.HymnNormalizer;
import com.adbelem43.harpa.importer.normalize.HymnValidator;
import com.adbelem43.harpa.importer.text.Excerpt;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.normalize.Rejection;
import com.adbelem43.harpa.importer.source.HymnSourceReader;
import com.adbelem43.harpa.importer.source.SourceHymn;
import com.adbelem43.harpa.importer.source.SourceReadException;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;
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
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Importa hinos de uma fonte: lê e normaliza tudo antes de abrir a transação (DT-03); grava só hinos novos ou
 * alterados, tudo em uma única transação (DT-05). Falhas esperadas voltam como relatório com {@code success=false}.
 *
 * <p>A transação é programática ({@link TransactionTemplate}) e não {@code @Transactional}: tudo que lê, valida e
 * normaliza roda antes de abrir a transação, que só envolve a gravação (feature 006, DT-11). O intervalo válido de
 * números (1 a 640) vem só de {@link HymnValidator}.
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

    /** Importa sem correções. */
    public ImportReport importFile(Path file, HymnSourceReader reader) {
        return importFile(file, reader, null);
    }

    /**
     * Importa aplicando o arquivo de correções ({@code correctionsFile} nulo = nenhum configurado; configurado mas
     * ausente = importa sem correções e o relatório avisa; malformado = falha sem gravar nada).
     */
    public ImportReport importFile(Path file, HymnSourceReader reader, Path correctionsFile) {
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
        try {
            sourceHymns = reader.read(file);
        } catch (SourceReadException e) {
            log.error("Falha ao ler a fonte", e);
            return ImportReport.failure(now, fileName, size, sha256, e.getMessage(), 0, List.of());
        }

        // correções: lidas e validadas ANTES de abrir a transação; malformado = falha sem gravar nada
        Corrections corrections = Corrections.empty();
        CorrectionsInfo correctionsInfo = CorrectionsInfo.none();
        if (correctionsFile != null) {
            try {
                boolean found = Files.isRegularFile(correctionsFile);
                correctionsInfo = new CorrectionsInfo(String.valueOf(correctionsFile), found);
                if (found) {
                    corrections = CorrectionsFile.read(correctionsFile);
                }
            } catch (CorrectionsFileException e) {
                log.error("Arquivo de correções inválido", e);
                return ImportReport.failure(now, fileName, size, sha256, e.getMessage(), sourceHymns.size(),
                        List.of());
            }
        }

        List<IgnoredHymn> ignored = new ArrayList<>();
        List<NormalizedHymn> valid = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (SourceHymn source : sourceHymns) {
            if (source.number() != null && !seen.add(source.number())) {
                ignored.add(new IgnoredHymn(source.number(), "número repetido no arquivo (vale a primeira ocorrência)"));
                continue;
            }
            switch (HymnNormalizer.normalize(source, corrections)) {
                case NormalizedHymn normalized -> valid.add(normalized);
                case Rejection rejection -> ignored.add(new IgnoredHymn(rejection.number(), rejection.reason()));
            }
        }
        List<CorrectionOutcome> unmatched = unmatched(corrections, valid);

        try {
            final long fileSize = size;
            final String fileHash = sha256;
            final CorrectionsInfo info = correctionsInfo;
            return transactionTemplate.execute(status ->
                    persist(now, fileName, fileSize, fileHash, sourceHymns.size(), valid, ignored, info, unmatched));
        } catch (RuntimeException e) {
            log.error("Falha ao gravar; nada foi gravado", e);
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return ImportReport.failure(now, fileName, size, sha256, reason, sourceHymns.size(), ignored);
        }
    }

    /** Correções de hinos que não foram importados (ausentes ou rejeitados): sem efeito, com o motivo. */
    private static List<CorrectionOutcome> unmatched(Corrections corrections, List<NormalizedHymn> valid) {
        Set<Integer> numbers = new HashSet<>();
        valid.forEach(n -> numbers.add(n.hymn().number()));
        List<CorrectionOutcome> out = new ArrayList<>();
        for (var t : corrections.titles()) {
            if (!numbers.contains(t.hymn())) {
                out.add(CorrectionOutcome.of(CorrectionOutcome.Status.NO_EFFECT, "hino não importado", t));
            }
        }
        for (var c : corrections.corrections()) {
            if (!numbers.contains(c.hymn())) {
                out.add(CorrectionOutcome.of(CorrectionOutcome.Status.NO_EFFECT, "hino não importado", c));
            }
        }
        return out;
    }

    private ImportReport persist(OffsetDateTime now, String fileName, long size, String sha256, int read,
                                 List<NormalizedHymn> valid, List<IgnoredHymn> ignored, CorrectionsInfo info,
                                 List<CorrectionOutcome> unmatched) {
        List<Integer> created = new ArrayList<>();
        List<UpdatedHymn> updated = new ArrayList<>();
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
                updated.add(new UpdatedHymn(hymn.number(), describeDifferences(current.get(), hymn)));
                writeRepository.save(hymn);
            }
        }

        List<Integer> missing = new ArrayList<>();
        for (int n = HymnValidator.MIN_NUMBER; n <= HymnValidator.MAX_NUMBER; n++) {
            if (!importedNumbers.contains(n)) {
                missing.add(n);
            }
        }
        List<Integer> kept = writeRepository.findAllNumbers().stream()
                .filter(n -> !importedNumbers.contains(n))
                .toList();

        return new ImportReport(now, fileName, size, sha256, true, null, read, valid.size(), created, updated,
                unchanged, ignored, missing, kept, writeRepository.countHymns(), writeRepository.countBlocks(),
                valid, info, unmatched);
    }

    static List<String> describeDifferences(Hymn before, Hymn after) {
        List<String> diffs = new ArrayList<>();
        if (!before.title().equals(after.title())) {
            diffs.add("título: \"" + before.title() + "\" -> \"" + after.title() + "\"");
        }
        String shapeBefore = shape(before);
        String shapeAfter = shape(after);
        if (!shapeBefore.equals(shapeAfter)) {
            diffs.add("blocos: " + before.blocks().size() + " (" + shapeBefore + ") -> " + after.blocks().size()
                    + " (" + shapeAfter + ")");
        }
        int common = Math.min(before.blocks().size(), after.blocks().size());
        for (int i = 0; i < common; i++) {
            HymnBlock b = before.blocks().get(i);
            HymnBlock a = after.blocks().get(i);
            if (b.type() != a.type() || b.lines().equals(a.lines())) {
                continue;
            }
            if (b.lines().size() != a.lines().size()) {
                diffs.add("bloco " + (i + 1) + ": " + b.lines().size() + " linhas -> " + a.lines().size()
                        + " linhas");
                continue;
            }
            for (int j = 0; j < b.lines().size(); j++) {
                Excerpt.Difference diff = Excerpt.difference(b.lines().get(j), a.lines().get(j));
                if (diff != null) {
                    diffs.add("bloco " + (i + 1) + ", linha " + (j + 1) + ": «" + diff.before().text() + "» → «"
                            + diff.after().text() + "»");
                }
            }
        }
        return diffs;
    }

    /** Ex.: "V4 C4 V4 C4" (tipo + número de linhas de cada bloco). */
    static String shape(Hymn hymn) {
        StringBuilder sb = new StringBuilder();
        for (HymnBlock block : hymn.blocks()) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(block.type().name().charAt(0)).append(block.lines().size());
        }
        return sb.toString();
    }
}
