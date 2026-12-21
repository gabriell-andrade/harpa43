package com.adbelem43.harpa.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.adbelem43.harpa.TestcontainersConfiguration;
import com.adbelem43.harpa.importer.source.SourceReadException;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("import")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HymnImportRunnerTests {

	private static final Path FICTITIOUS = Paths.get("src", "test", "resources", "importer", "hinos-ficticios.json")
			.toAbsolutePath();
	private static Path reportFile;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) throws IOException {
		reportFile = Files.createTempDirectory("harpa-import-test").resolve("sub").resolve("relatorio.md");
		registry.add("harpa.import.file", FICTITIOUS::toString);
		registry.add("harpa.import.report", reportFile::toString);
	}

	@MockitoBean
	private ImportExit importExit;

	@Autowired
	private ApplicationContext context;

	@Autowired
	private HymnImportRunner runner;

	@Autowired
	private HymnImportService service;

	@Test
	void runnerExistsWithImportProfileAndImportsAtStartup() throws IOException {
		assertThat(context.getBeansOfType(HymnImportRunner.class)).hasSize(1);
		assertThat(reportFile).exists();
		assertThat(runner.execute()).isZero();
		assertThat(Files.readString(reportFile)).contains("CONCLUÍDA").contains("## Resumo");
	}

	@Test
	void missingFileExitsWithOne() {
		var properties = new ImportProperties("nao-existe.json", reportFile.resolveSibling("falha.md").toString(), null, null);
		var failing = new HymnImportRunner(service, properties, importExit, context);

		assertThat(failing.execute()).isEqualTo(1);
		assertThat(reportFile.resolveSibling("falha.md")).exists();
	}

	@Test
	void unexpectedExceptionExitsWithOne() {
		var brokenService = mock(HymnImportService.class);
		when(brokenService.importFile(any(), any(), any())).thenThrow(new SourceReadException("boom"));
		var broken = new HymnImportRunner(brokenService, new ImportProperties("x.json", "y.md", null, null), importExit, context);

		assertThat(broken.execute()).isEqualTo(1);
	}

	@Test
	void withReportDirKeepsHistoryAndDoesNotRewriteWhenNothingChanged() throws IOException {
		Path dir = Files.createTempDirectory("harpa-import-history");
		Path fixed = dir.resolve("fixo.md");
		var properties = new ImportProperties(FICTITIOUS.toString(), fixed.toString(),
				Paths.get("src", "test", "resources", "importer", "correcoes-ficticias.json").toAbsolutePath()
						.toString(),
				dir.toString());
		var withHistory = new HymnImportRunner(service, properties, importExit, context);

		assertThat(withHistory.execute()).isZero();
		assertThat(fixed).exists();
		String firstFixed = Files.readString(fixed);
		try (var files = Files.list(dir.resolve("importacao"))) {
			assertThat(files.toList()).hasSize(1);
		}

		// segunda execução: nada mudou no banco; o relatório (sem mudança) vai para o histórico, o fixo fica
		assertThat(withHistory.execute()).isZero();
		try (var files = Files.list(dir.resolve("importacao"))) {
			assertThat(files.toList()).hasSize(2);
		}
		assertThat(Files.readString(fixed)).isEqualTo(firstFixed);

		// terceira: igual à segunda (fora a data), nada novo é gravado
		assertThat(withHistory.execute()).isZero();
		try (var files = Files.list(dir.resolve("importacao"))) {
			assertThat(files.toList()).hasSize(2);
		}
		assertThat(Files.readString(fixed)).isEqualTo(firstFixed);
		assertThat(firstFixed).contains("## Correções").contains("Aplicadas:");
	}

	@Test
	void missingParametersExitWithTwo() {
		var noFile = new HymnImportRunner(service, new ImportProperties(null, "r.md", null, null), importExit, context);
		var noReport = new HymnImportRunner(service, new ImportProperties("x.json", " ", null, null), importExit, context);

		assertThat(noFile.execute()).isEqualTo(2);
		assertThat(noReport.execute()).isEqualTo(2);
	}

	@Test
	void runDelegatesTheExitCodeToImportExit() {
		var noFile = new HymnImportRunner(service, new ImportProperties("", "", null, null), importExit, context);

		noFile.run(null);

		verify(importExit).exit(context, 2);
	}
}
