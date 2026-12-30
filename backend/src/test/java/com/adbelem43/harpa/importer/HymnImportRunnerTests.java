package com.adbelem43.harpa.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.adbelem43.harpa.TestcontainersConfiguration;
import com.adbelem43.harpa.importer.source.SourceReadException;

@ExtendWith(OutputCaptureExtension.class)
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("import")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HymnImportRunnerTests {

	private static Path reportFile;
	private static Path baselineFile;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) throws IOException {
		reportFile = Files.createTempDirectory("harpa-import-test").resolve("sub").resolve("relatorio.md");
		Path source = FictitiousSource.complete().write(Files.createTempFile("harpa-fonte", ".json"));
		registry.add("harpa.import.file", source::toString);
		registry.add("harpa.import.report", reportFile::toString);
		baselineFile = FictitiousSource.writeBaseline(Files.createTempFile("harpa-anterior", ".csv"));
		registry.add("harpa.import.baseline", baselineFile::toString);
	}

	@MockitoBean
	private ImportExit importExit;

	@Autowired
	private ApplicationContext context;

	@Autowired
	private HymnImportRunner runner;

	@Autowired
	private HymnImportService service;

	private HymnImportRunner runnerWith(String file, String report, String baseline) {
		return new HymnImportRunner(service, new ImportProperties(file, report, baseline), importExit, context);
	}

	private static long datedCopies() throws IOException {
		try (var files = Files.list(reportFile.resolveSibling("importacao"))) {
			return files.count();
		}
	}

	@Test
	void runnerExistsWithImportProfileAndImportsAtStartup() throws IOException {
		assertThat(context.getBeansOfType(HymnImportRunner.class)).hasSize(1);
		assertThat(reportFile).exists();
		assertThat(datedCopies()).isEqualTo(1);

		// execução sem mudança: atualiza o relatório, sem cópia datada nova
		assertThat(runner.execute()).isZero();
		assertThat(Files.readString(reportFile)).contains("CONCLUÍDA").contains("## Resumo");
		assertThat(datedCopies()).isEqualTo(1);
	}

	@Test
	void datedCopyNeverOverwritesAnother(@TempDir Path dir) throws IOException {
		ImportReport report = ImportReport.failure(OffsetDateTime.parse("2026-12-30T10:00:00-03:00"), "f", 0, "",
				"motivo", 0, java.util.List.of());

		Path first = HymnImportRunner.writeDatedCopy("um", dir, report);
		Path second = HymnImportRunner.writeDatedCopy("dois", dir, report);

		assertThat(second).isNotEqualTo(first);
		assertThat(first).hasContent("um");
		assertThat(second).hasContent("dois");
	}

	@Test
	void missingFileExitsWithOne() {
		var failing = runnerWith("nao-existe.json", reportFile.resolveSibling("falha.md").toString(),
				baselineFile.toString());

		assertThat(failing.execute()).isEqualTo(1);
		assertThat(reportFile.resolveSibling("falha.md")).exists();
	}

	@Test
	void unexpectedExceptionExitsWithOneWithoutPrintingItsMessage(CapturedOutput output) {
		var brokenService = mock(HymnImportService.class);
		when(brokenService.importFile(any(), any(), any())).thenThrow(new SourceReadException("linha inventada"));
		var broken = new HymnImportRunner(brokenService, new ImportProperties("x.json", "y.md", "z.csv"), importExit,
				context);

		assertThat(broken.execute()).isEqualTo(1);
		assertThat(output.getAll()).contains("SourceReadException").doesNotContain("linha inventada");
	}

	@Test
	void missingParametersExitWithTwo() {
		assertThat(runnerWith(null, "r.md", "b.csv").execute()).isEqualTo(2);
		assertThat(runnerWith("x.json", " ", "b.csv").execute()).isEqualTo(2);
		assertThat(runnerWith("x.json", "r.md", null).execute()).isEqualTo(2);
	}

	@Test
	void runDelegatesTheExitCodeToImportExit() {
		var noFile = runnerWith("", "", "");

		noFile.run(null);

		verify(importExit).exit(context, 2);
	}
}
