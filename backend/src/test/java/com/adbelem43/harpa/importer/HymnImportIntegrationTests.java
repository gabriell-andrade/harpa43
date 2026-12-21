package com.adbelem43.harpa.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.adbelem43.harpa.HymnFixtures;
import com.adbelem43.harpa.TestcontainersConfiguration;
import com.adbelem43.harpa.importer.source.AdoniasV3Reader;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.repository.HymnRepository;
import com.adbelem43.harpa.repository.HymnWriteRepository;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "spring.flyway.clean-disabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class HymnImportIntegrationTests {

	private static final Path DIR = Paths.get("src", "test", "resources", "importer");
	private static final Path FICTITIOUS = DIR.resolve("hinos-ficticios.json");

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

	private final AdoniasV3Reader reader = new AdoniasV3Reader();

	@BeforeEach
	void resetSchema() {
		flyway.clean();
		flyway.migrate();
	}

	private long count(String sql) {
		return jdbcClient.sql(sql).query(Long.class).single();
	}

	@Test
	void importsFictitiousFile() {
		ImportReport report = service.importFile(FICTITIOUS, reader);

		assertThat(report.success()).isTrue();
		assertThat(report.read()).isEqualTo(16);
		assertThat(report.valid()).isEqualTo(10);
		assertThat(report.created()).containsExactly(1, 2, 3, 4, 5, 6, 8, 9, 10);
		assertThat(report.updated()).extracting(ImportReport.UpdatedHymn::number).containsExactly(7);
		assertThat(report.unchanged()).isZero();
		assertThat(report.ignored()).extracting(ImportReport.IgnoredHymn::number)
				.containsExactlyInAnyOrder(11, 12, 13, 0, 641, 2);
		assertThat(report.ignored()).allSatisfy(i -> assertThat(i.reason()).isNotBlank());
		assertThat(report.keptOutsideSource()).containsExactly(467);
		assertThat(report.missingFromSource()).hasSize(630).doesNotContain(1, 7, 10).contains(467, 640);
		assertThat(report.totalHymns()).isEqualTo(11);
		assertThat(report.totalHymns()).isEqualTo(count("select count(*) from hymn"));
		assertThat(report.totalBlocks()).isEqualTo(count("select count(*) from hymn_block"));
		assertThat(report.totalHymns()).isEqualTo(report.created().size() + report.updated().size()
				+ report.unchanged() + report.keptOutsideSource().size());
		assertThat(ImportReportWriter.render(report)).contains("CONCLUÍDA");

		// 467 intacto; 7 sobrescrito com a letra fictícia (8 blocos)
		assertThat(hymnRepository.findByNumber(467)).contains(HymnFixtures.hymn467());
		Hymn seven = hymnRepository.findByNumber(7).orElseThrow();
		assertThat(seven.title()).isEqualTo("Cristo Ficticio, Sim!");
		assertThat(seven.blocks()).hasSize(8);
		assertThat(seven.blocks()).extracting(b -> b.type()).containsExactly(BlockType.VERSE, BlockType.CHORUS,
				BlockType.VERSE, BlockType.CHORUS, BlockType.VERSE, BlockType.CHORUS, BlockType.VERSE,
				BlockType.CHORUS);
		assertThat(seven.blocks().get(6).lines()).containsExactly("Sete quatro linha a", "Sete quatro linha b");
		assertThat(report.updated().get(0).differences()).isNotEmpty();

		// limpeza e autoria
		assertThat(count("select count(*) from hymn_block b, unnest(b.lines) l "
				+ "where l ~ '<[^>]+>' or btrim(l) = '' or l <> btrim(l)")).isZero();
		assertThat(count("select count(*) from hymn_block b, unnest(b.lines) l "
				+ "where l ~ '^\\s*([A-Z][a-z]{0,2}\\.\\s*)+[A-Z]?[\\s.,;]*$' or l ~* '^autor(es)?\\s*:'")).isZero();
		assertThat(hymnRepository.findByNumber(5).orElseThrow().blocks().get(0).lines())
				.containsExactly("Linha com quebra", "no meio", "Linha com espacos", "Linha final solta");
		assertThat(hymnRepository.findByNumber(10).orElseThrow().title()).isEqualTo("Guia-me P'ra Sempre, Senhor");
		assertThat(hymnRepository.findByNumber(3).orElseThrow().blocks()).hasSize(8);
		assertThat(hymnRepository.findByNumber(8).orElseThrow().blocks().get(1).lines())
				.containsExactly("Louvai ao Autor da luz", "Ó.");
	}

	@Test
	void secondRunChangesNothing() {
		ImportReport first = service.importFile(FICTITIOUS, reader);
		List<Long> idsBefore = jdbcClient.sql("select id from hymn order by number").query(Long.class).list();
		long blocksBefore = count("select count(*) from hymn_block");

		ImportReport second = service.importFile(FICTITIOUS, reader);

		assertThat(first.success()).isTrue();
		assertThat(second.success()).isTrue();
		assertThat(second.created()).isEmpty();
		assertThat(second.updated()).isEmpty();
		assertThat(second.unchanged()).isEqualTo(10);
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

		ImportReport report = service.importFile(FICTITIOUS, reader);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("falha simulada");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
		assertThat(count("select count(*) from hymn_block")).isEqualTo(16);
		assertThat(hymnRepository.findByNumber(7)).contains(HymnFixtures.hymn7());
		assertThat(ImportReportWriter.render(report)).contains("FALHOU: ").contains("falha simulada")
				.contains("nada foi gravado");
	}

	private static final Path CORRECTIONS = DIR.resolve("correcoes-ficticias.json");

	@Test
	void importsWithCorrections() {
		ImportReport report = service.importFile(FICTITIOUS, reader, CORRECTIONS);

		assertThat(report.success()).isTrue();
		// texto e título corrigidos no banco
		assertThat(hymnRepository.findByNumber(10).orElseThrow().title()).isEqualTo("Guia-me Pelo Caminho");
		assertThat(hymnRepository.findByNumber(9).orElseThrow().blocks().get(0).lines().get(4))
				.isEqualTo("fim E colada");
		// coro do hino 7 corrigido nas 4 cópias; os outros blocos intactos
		Hymn seven = hymnRepository.findByNumber(7).orElseThrow();
		var choruses = seven.blocks().stream().filter(b -> b.type() == BlockType.CHORUS).toList();
		assertThat(choruses).hasSize(4);
		assertThat(choruses).allSatisfy(b -> assertThat(b.lines()).containsExactly("Sete coro corrigido a",
				"Sete coro linha b"));
		assertThat(seven.blocks().get(0).lines()).containsExactly("Sete um linha a", "Sete um linha b");
		// hino com dois coros: corrigir o segundo não mexe no primeiro
		var three = hymnRepository.findByNumber(3).orElseThrow().blocks().stream()
				.filter(b -> b.type() == BlockType.CHORUS).map(b -> b.lines().get(0)).distinct().toList();
		assertThat(three).containsExactly("Primeiro coro ficticio", "Terceiro coro ficticio");

		// aplicadas, sem efeito e inválidas no relatório
		String md = ImportReportWriter.render(report);
		assertThat(md).contains("## Correções").contains("- Aplicadas: 4 (títulos: 1)")
				.contains("- Sem efeito: 3").contains("- Inválidas: 1")
				.contains("hino 1, bloco 1, linha 1: «inexistente» → «x» — sem efeito")
				.contains("hino 1, título: «Titulo Que Nao Bate» → «Qualquer» — sem efeito")
				.contains("hino 500, bloco 1, linha 1: «a» → «b» — sem efeito: hino não importado")
				.contains("inválida: o trecho a trocar é a linha inteira")
				.doesNotContain("Coro que abre o hino");
		assertThat(ImportReportWriter.summary(report)).contains("Correções aplicadas: 4 (títulos: 1); sem efeito: 4");
		assertThat(md).contains("## Linhas suspeitas: antes e depois").contains("| PALAVRA_COLADA | 1 | 0 |");
		assertThat(md).contains("resolvido por correção de título");
	}

	@Test
	void reimportWithCorrectionsKeepsThemAndChangesNothing() {
		ImportReport first = service.importFile(FICTITIOUS, reader, CORRECTIONS);
		long hymns = count("select count(*) from hymn");
		long blocks = count("select count(*) from hymn_block");

		ImportReport second = service.importFile(FICTITIOUS, reader, CORRECTIONS);

		assertThat(first.success()).isTrue();
		assertThat(second.success()).isTrue();
		assertThat(second.created()).isEmpty();
		assertThat(second.updated()).isEmpty();
		assertThat(second.unchanged()).isEqualTo(10);
		assertThat(count("select count(*) from hymn")).isEqualTo(hymns);
		assertThat(count("select count(*) from hymn_block")).isEqualTo(blocks);
		assertThat(hymnRepository.findByNumber(10).orElseThrow().title()).isEqualTo("Guia-me Pelo Caminho");
		assertThat(ImportReportWriter.render(second)).contains("- Atualizados: 0");
	}

	@Test
	void importingCorrectionsOverAnImportedBaseReportsOnlyShortExcerpts() {
		service.importFile(FICTITIOUS, reader);
		ImportReport report = service.importFile(FICTITIOUS, reader, CORRECTIONS);

		assertThat(report.updated()).extracting(ImportReport.UpdatedHymn::number).containsExactly(3, 7, 9, 10);
		String md = ImportReportWriter.render(report);
		assertThat(md).contains("bloco 2, linha 1: «coro linha a» → «coro corrigido a»");
		assertThat(md).doesNotContain("Sete coro linha a / Sete coro linha b");
	}

	@Test
	void missingCorrectionsFileImportsWithoutThemAndWarns() {
		ImportReport report = service.importFile(FICTITIOUS, reader, DIR.resolve("nao-existe-correcoes.json"));

		assertThat(report.success()).isTrue();
		assertThat(hymnRepository.findByNumber(10).orElseThrow().title()).isEqualTo("Guia-me P'ra Sempre, Senhor");
		assertThat(ImportReportWriter.render(report)).contains("AVISO: arquivo de correções não encontrado");
	}

	@Test
	void malformedCorrectionsFailBeforeWritingAnything() {
		ImportReport report = service.importFile(FICTITIOUS, reader, DIR.resolve("correcoes-malformado.json"));

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("malformado").contains("\"para\"");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
		assertThat(count("select count(*) from hymn_block")).isEqualTo(16);
		assertThat(hymnRepository.findByNumber(7)).contains(HymnFixtures.hymn7());
	}

	@Test
	void failureDuringWritingWithCorrectionsRollsBackEverything() {
		doCallRealMethod().doCallRealMethod().doThrow(new IllegalStateException("falha simulada"))
				.when(writeRepository).save(any());

		ImportReport report = service.importFile(FICTITIOUS, reader, CORRECTIONS);

		assertThat(report.success()).isFalse();
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
		assertThat(count("select count(*) from hymn_block")).isEqualTo(16);
		assertThat(hymnRepository.findByNumber(7)).contains(HymnFixtures.hymn7());
	}

	@Test
	void invalidJsonFailsBeforeTouchingTheDatabase() {
		ImportReport report = service.importFile(DIR.resolve("hinos-json-invalido.json"), reader);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("JSON inválido");
		assertThat(count("select count(*) from hymn")).isEqualTo(2);
		assertThat(hymnRepository.findByNumber(7)).contains(HymnFixtures.hymn7());
	}

	@Test
	void missingFileFailsWithMessage() {
		ImportReport report = service.importFile(DIR.resolve("nao-existe.json"), reader);

		assertThat(report.success()).isFalse();
		assertThat(report.failureReason()).contains("Arquivo não encontrado");
	}
}
