package com.adbelem43.harpa.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;

import java.io.IOException;
import java.nio.file.Files;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.adbelem43.harpa.HymnFixtures;
import com.adbelem43.harpa.TestcontainersConfiguration;
import com.adbelem43.harpa.importer.source.DanielLiberatoReader;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.repository.HymnRepository;
import com.adbelem43.harpa.repository.HymnWriteRepository;

@ExtendWith(OutputCaptureExtension.class)
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "spring.flyway.clean-disabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HymnImportIntegrationTests {

	private static final Path DIR = Paths.get("src", "test", "resources", "importer");

	@TempDir
	static Path tempDir;

	private static Path fictitious;
	private static Path baseline;

	@BeforeAll
	static void writeSource() {
		fictitious = FictitiousSource.withCases().write(tempDir.resolve("fonte.json"));
		baseline = FictitiousSource.writeBaseline(tempDir.resolve("anterior.csv"), "7;4;2", "9;2;1");
	}

	@Autowired
	private HymnImportService service;

	@Autowired
	private HymnRepository hymnRepository;

	@Autowired
	private JdbcClient jdbcClient;

	@Autowired
	private Flyway flyway;

	@MockitoSpyBean
	private HymnWriteRepository writeRepository;

	private final DanielLiberatoReader reader = new DanielLiberatoReader();

	@BeforeEach
	void resetSchema() {
		flyway.clean();
		flyway.migrate();
		// hinos fictícios que já estavam no banco antes da importação (a V4 deixa o banco vazio)
		writeRepository.save(HymnFixtures.hymn7());
		writeRepository.save(HymnFixtures.hymn467());
	}

	private long count(String sql) {
		return jdbcClient.sql(sql).query(Long.class).single();
	}

	@Test
	void importsFictitiousFile() {
		ImportReport report = service.importFile(fictitious, reader, baseline);

		assertThat(report.success()).isTrue();
		assertThat(report.read()).isEqualTo(640);
		assertThat(report.valid()).isEqualTo(637);
		assertThat(report.created()).hasSize(636).contains(1, 9, 640).doesNotContain(7, 11, 12, 467);
		assertThat(report.updated()).containsExactly(7);
		assertThat(report.unchanged()).isZero();
		assertThat(report.ignored()).extracting(ImportReport.IgnoredHymn::number).containsExactly(11, 12, 467);
		assertThat(report.ignored()).allSatisfy(i -> assertThat(i.reason()).isNotBlank());
		assertThat(report.removed()).extracting(ImportReport.IgnoredHymn::number).containsExactly(467);
		assertThat(report.removed().get(0).reason()).contains("prefixo do número");
		assertThat(report.structureChanges()).extracting(StructureComparison.Change::number).contains(7, 9);
		assertThat(report.totalHymns()).isEqualTo(637).isEqualTo(count("select count(*) from hymn"));
		assertThat(report.totalBlocks()).isEqualTo(count("select count(*) from hymn_block"));
		assertThat(ImportReportWriter.render(report)).contains("CONCLUÍDA");

		// 467 rejeitado sai do banco, com o texto antigo; 7 é sobrescrito, com autoria removida e coro repetido
		assertThat(hymnRepository.findByNumber(467)).isEmpty();
		assertNoLyrics(ImportReportWriter.render(report));
		Hymn seven = hymnRepository.findByNumber(7).orElseThrow();
		assertThat(seven.title()).isEqualTo("Canto do Teste, Sim!");
		assertThat(seven.blocks()).extracting(b -> b.type()).containsExactly(BlockType.VERSE, BlockType.CHORUS,
				BlockType.VERSE, BlockType.CHORUS, BlockType.VERSE, BlockType.CHORUS, BlockType.VERSE,
				BlockType.CHORUS);
		assertThat(seven.blocks().get(6).lines()).containsExactly("Sete quatro a", "Sete quatro b");

		// estrofe embutida no coro vira estrofe própria
		assertThat(hymnRepository.findByNumber(9).orElseThrow().blocks()).extracting(b -> b.lines().get(0))
				.containsExactly("Nove um a", "Nove coro a", "Nove dois a", "Nove coro a", "Nove três a",
						"Nove coro a");

		assertThat(count("select count(*) from hymn_block b, unnest(b.lines) l "
				+ "where l ~ '<[^>]+>' or btrim(l) = '' or l <> btrim(l)")).isZero();
	}

	@Test
	void fileMissingANumberFailsWithoutChangingTheDatabase() {
		Path incomplete = FictitiousSource.complete().without(300).write(tempDir.resolve("incompleto.json"));

		ImportReport report = service.importFile(incomplete, reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("faltam 1 hino(s)");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
	}

	private static void assertNoLyrics(String text) {
		assertThat(text).doesNotContain("inventada", "Canto", "Sete ", "Nove ", "Refrão", "Estrofe inventada",
				"M.N.O.", "segunda linha");
	}

	@Test
	void removesHymnThatIsNotInTheSource() {
		writeRepository.save(new Hymn(900, "Hino antigo fictício", HymnFixtures.hymn7().blocks()));

		ImportReport report = service.importFile(fictitious, reader, baseline);

		assertThat(report.removed()).extracting(ImportReport.IgnoredHymn::number).containsExactly(467, 900);
		assertThat(report.removed().get(1).reason()).isEqualTo("não está na fonte");
		assertThat(hymnRepository.findByNumber(900)).isEmpty();
		assertThat(count("select count(*) from hymn_block b left join hymn h on h.id = b.hymn_id "
				+ "where h.id is null")).isZero();
	}

	@Test
	void fileWithoutAnyValidHymnChangesNothing() {
		FictitiousSource source = FictitiousSource.complete();
		for (int n = 1; n <= 640; n++) {
			source.hymn(n, "Canto sem número", "", "linha inventada");
		}

		ImportReport report = service.importFile(source.write(tempDir.resolve("vazio.json")), reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("nenhum hino válido");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
	}

	@Test
	void invalidBaselineFailsBeforeTouchingTheDatabase() {
		ImportReport report = service.importFile(fictitious, reader, tempDir.resolve("nao-existe.csv"));

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("estrutura anterior");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
	}

	@Test
	void wrongRootFailsBeforeTouchingTheDatabase() throws IOException {
		Path list = Files.writeString(tempDir.resolve("lista.json"), "[]");

		ImportReport report = service.importFile(list, reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("raiz");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
	}

	@Test
	void failureWhileRemovingRollsBackTheWrites() {
		doThrow(new IllegalStateException("falha simulada")).when(writeRepository).deleteAllExcept(any());

		ImportReport report = service.importFile(fictitious, reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
		assertThat(hymnRepository.findByNumber(7)).contains(HymnFixtures.hymn7());
	}

	@Test
	void databaseErrorNeverExposesLyricsInReportOrLog(CapturedOutput output) {
		jdbcClient.sql("alter table hymn_block add constraint test_reject check (array_to_string(lines, ' ') "
				+ "not like 'Sete%')").update();

		ImportReport report = service.importFile(fictitious, reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).isEqualTo("erro ao gravar no banco de dados (SQLState 23514)");
		assertNoLyrics(ImportReportWriter.render(report));
		assertNoLyrics(report.failureReason());
		assertThat(output.getAll()).contains("SQLState 23514")
				.doesNotContain("Sete um", "Sete coro", "Failing row", "Canto do Teste");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
	}

	@Test
	void secondRunChangesNothing() {
		ImportReport first = service.importFile(fictitious, reader, baseline);
		List<Long> idsBefore = jdbcClient.sql("select id from hymn order by number").query(Long.class).list();
		long blocksBefore = count("select count(*) from hymn_block");

		ImportReport second = service.importFile(fictitious, reader, baseline);

		assertThat(first.success()).isTrue();
		assertThat(second.success()).isTrue();
		assertThat(second.created()).isEmpty();
		assertThat(second.updated()).isEmpty();
		assertThat(second.removed()).isEmpty();
		assertThat(second.changedDatabase()).isFalse();
		assertThat(second.unchanged()).isEqualTo(637);
		assertThat(second.totalHymns()).isEqualTo(first.totalHymns());
		assertThat(second.totalBlocks()).isEqualTo(first.totalBlocks());
		assertThat(count("select count(*) from hymn_block")).isEqualTo(blocksBefore);
		assertThat(jdbcClient.sql("select id from hymn order by number").query(Long.class).list())
				.isEqualTo(idsBefore);
		assertThat(count("select count(*) from (select hymn_id, position from hymn_block "
				+ "group by hymn_id, position having count(*) > 1) d")).isZero();
		assertThat(count("select count(*) from (select hymn_id from hymn_block group by hymn_id "
				+ "having max(position) <> count(*)) d")).isZero();
	}

	@Test
	void failureDuringWritingRollsBackEverything() {
		doCallRealMethod().doCallRealMethod().doThrow(new IllegalStateException("falha simulada"))
				.when(writeRepository).save(any());

		ImportReport report = service.importFile(fictitious, reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("erro ao gravar no banco de dados")
				.doesNotContain("falha simulada");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
		assertThat(count("select count(*) from hymn_block")).isEqualTo(16);
		assertThat(hymnRepository.findByNumber(7)).contains(HymnFixtures.hymn7());
		assertThat(ImportReportWriter.render(report)).contains("FALHOU: ").contains("nada foi gravado");
	}

	@Test
	void invalidJsonFailsBeforeTouchingTheDatabase() {
		ImportReport report = service.importFile(DIR.resolve("hinos-json-invalido.json"), reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("JSON inválido");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
		assertThat(hymnRepository.findByNumber(7)).contains(HymnFixtures.hymn7());
	}

	@Test
	void missingFileFailsWithMessage() {
		ImportReport report = service.importFile(DIR.resolve("nao-existe.json"), reader, baseline);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("Arquivo não encontrado");
	}
}
