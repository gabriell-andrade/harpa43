package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.report.ReportHistory;
import com.adbelem43.harpa.importer.source.AdoniasV3Reader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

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
        try {
            Path corrections = isBlank(properties.corrections()) ? null : Path.of(properties.corrections());
            ImportReport report = service.importFile(Path.of(properties.file()), new AdoniasV3Reader(), corrections);
            Path reportPath = Path.of(properties.report());
            String content = ImportReportWriter.render(report);
            if (isBlank(properties.reportDir())) {
                if (reportPath.toAbsolutePath().getParent() != null) {
                    Files.createDirectories(reportPath.toAbsolutePath().getParent());
                }
                Files.writeString(reportPath, content);
            } else {
                var saved = ReportHistory.save(content, Path.of(properties.reportDir()).resolve("importacao"),
                        "importacao", reportPath, report.hadChanges(), !report.success(), LocalDateTime.now());
                System.out.println("Histórico: " + saved.message()
                        + (saved.fixedUpdated() ? "; relatório fixo atualizado" : "; relatório fixo mantido"));
            }

            System.out.println(ImportReportWriter.summary(report));
            if (report.success()) {
                System.out.println("Relatório completo: " + reportPath);
                return EXIT_OK;
            }
            System.err.println("Importação falhou: " + report.failureReason() + " (nada foi gravado)");
            System.err.println("Relatório: " + reportPath);
            return EXIT_FAILURE;
        } catch (Exception e) {
            log.error("Falha inesperada na importação", e);
            System.err.println("Importação falhou: " + e.getMessage() + " (veja o log para detalhes)");
            return EXIT_FAILURE;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
