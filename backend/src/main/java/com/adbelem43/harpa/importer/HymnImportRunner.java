package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.source.DanielLiberatoReader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.format.DateTimeFormatter;

/**
 * Roda a importação e encerra o processo. Só existe com o perfil {@code import}.
 * Exit 0 = concluída; 1 = falha; 2 = parâmetro obrigatório ausente.
 */
@Component
@Profile("import")
@EnableConfigurationProperties(ImportProperties.class)
public class HymnImportRunner implements ApplicationRunner {

    public static final int EXIT_OK = 0;
    public static final int EXIT_FAILURE = 1;
    public static final int EXIT_MISSING_PARAMETER = 2;

    private static final Logger log = LoggerFactory.getLogger(HymnImportRunner.class);

    private static final DateTimeFormatter COPY_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final HymnImportService service;
    private final ImportProperties properties;
    private final ImportExit importExit;
    private final ApplicationContext context;

    public HymnImportRunner(HymnImportService service, ImportProperties properties, ImportExit importExit,
                            ApplicationContext context) {
        this.service = service;
        this.properties = properties;
        this.importExit = importExit;
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments args) {
        importExit.exit(context, execute());
    }

    int execute() {
        if (isBlank(properties.file())) {
            System.err.println("Parâmetro obrigatório ausente: --harpa.import.file=<caminho do JSON>");
            return EXIT_MISSING_PARAMETER;
        }
        if (isBlank(properties.report())) {
            System.err.println("Parâmetro obrigatório ausente: --harpa.import.report=<caminho do relatório .md>");
            return EXIT_MISSING_PARAMETER;
        }
        if (isBlank(properties.baseline())) {
            System.err.println("Parâmetro obrigatório ausente: --harpa.import.baseline=<caminho do CSV>");
            return EXIT_MISSING_PARAMETER;
        }
        ImportReport report = null;
        try {
            report = service.importFile(Path.of(properties.file()), new DanielLiberatoReader(),
                    Path.of(properties.baseline()));
            Path reportPath = Path.of(properties.report()).toAbsolutePath();
            writeReport(report, reportPath);

            System.out.println(ImportReportWriter.summary(report));
            if (report.success()) {
                System.out.println("Relatório completo: " + reportPath);
                return EXIT_OK;
            }
            System.err.println("Importação falhou: " + report.failureReason() + " (nada foi gravado)");
            System.err.println("Relatório: " + reportPath);
            return EXIT_FAILURE;
        } catch (Exception e) {
            // só a classe: a mensagem de uma falha inesperada pode trazer conteúdo dos hinos (DT-09)
            log.error("Falha inesperada na importação ({})", e.getClass().getName());
            boolean saved = report != null && report.success();
            System.err.println((saved ? "Os hinos foram gravados, mas o relatório não pôde ser escrito"
                    : "Importação falhou") + " (" + e.getClass().getSimpleName() + ")");
            return EXIT_FAILURE;
        }
    }

    /** Grava o relatório e, se o banco mudou, uma cópia datada que nunca sobrescreve outra. */
    private void writeReport(ImportReport report, Path reportPath) throws IOException {
        String content = ImportReportWriter.render(report);
        Files.createDirectories(reportPath.getParent());
        Files.writeString(reportPath, content);
        if (report.changedDatabase()) {
            writeDatedCopy(content, reportPath.resolveSibling("importacao"), report);
        }
    }

    static Path writeDatedCopy(String content, Path directory, ImportReport report) throws IOException {
        Files.createDirectories(directory);
        String base = "importacao-hinos-" + report.generatedAt().format(COPY_STAMP);
        for (int attempt = 1; ; attempt++) {
            Path copy = directory.resolve(base + (attempt == 1 ? "" : "-" + attempt) + ".md");
            try {
                return Files.writeString(copy, content, StandardOpenOption.CREATE_NEW);
            } catch (FileAlreadyExistsException e) {
                log.debug("Cópia já existe, tentando o próximo nome: {}", copy);
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
