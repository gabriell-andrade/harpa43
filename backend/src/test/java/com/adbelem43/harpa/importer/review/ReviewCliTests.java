package com.adbelem43.harpa.importer.review;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** A CLI de ponta a ponta, com arquivos fictícios em pasta temporária (nenhuma letra real). */
class ReviewCliTests {

    private static final Path TEST_DICT = Paths.get("src", "test", "resources", "importer", "dicionario-teste");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 10, 0, 0);

    private static final String SOURCE = """
            [
              {"n": 601, "title": "TITULO FICTICIO", "groups": [
                {"type": "v", "num": 1, "lines": ["alfa beta alfaBeta gama", "alfa trolim beta"]},
                {"type": "c", "num": null, "lines": ["beta alfa beta"]}
              ]},
              {"n": 602, "title": "GUIA-ME P'RA SEMPRE, SENHOR", "groups": [
                {"type": "v", "num": 1, "lines": ["alfa beta alfa"]}
              ]}
            ]
            """;

    @TempDir
    Path dir;

    private Path source;
    private Path corrections;
    private Path forms;
    private Path dictionary;
    private Path work;
    private String out;
    private String err;

    @BeforeEach
    void setUp() throws IOException {
        source = dir.resolve("hinos.json");
        corrections = dir.resolve("correcoes.json");
        forms = dir.resolve("formas-antigas.txt");
        dictionary = dir.resolve("dicionario");
        work = dir.resolve("dev");
        Files.writeString(source, SOURCE, StandardCharsets.UTF_8);
        Files.writeString(corrections, "{\n  \"versao\": 1,\n  \"titulos\": [],\n  \"correcoes\": [],\n"
                + "  \"aceitos\": []\n}\n", StandardCharsets.UTF_8);
        Files.writeString(forms, "# base\nvossa\n", StandardCharsets.UTF_8);
        Files.createDirectories(dictionary);
        Files.copy(TEST_DICT.resolve("teste.aff"), dictionary.resolve("pt_BR.aff"));
        Files.copy(TEST_DICT.resolve("teste.dic"), dictionary.resolve("pt_BR.dic"));
    }

    private int run(String... extra) {
        List<String> args = new ArrayList<>(List.of("--fonte=" + source, "--correcoes=" + corrections,
                "--formas=" + forms, "--dicionario=" + dictionary, "--trabalho=" + work));
        args.addAll(List.of(extra));
        return runRaw(args.toArray(new String[0]));
    }

    private int runRaw(String... args) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        ByteArrayOutputStream e = new ByteArrayOutputStream();
        int code = ReviewCli.run(args, new PrintStream(o, true, StandardCharsets.UTF_8),
                new PrintStream(e, true, StandardCharsets.UTF_8), NOW);
        out = o.toString(StandardCharsets.UTF_8);
        err = e.toString(StandardCharsets.UTF_8);
        return code;
    }

    private Path lot() {
        return work.resolve("revisao").resolve("lote-atual.md");
    }

    private long count(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return 0;
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.count();
        }
    }

    private static String fill(String md, String id, String decision, String correction) {
        int at = md.indexOf("### " + id);
        int d = md.indexOf("- decisão:", at);
        int c = md.indexOf("- correção:", d);
        int cEnd = md.indexOf('\n', c);
        return md.substring(0, d) + "- decisão: " + decision + "\n- correção: " + correction + md.substring(cEnd);
    }

    @Test
    void geraOLoteComAMaiorConfiancaEOsArquivosDeTrabalho() throws IOException {
        assertThat(run()).isZero();

        String lot = Files.readString(lot(), StandardCharsets.UTF_8);
        assertThat(lot).contains("PALAVRA_COLADA · alta").contains("TITULO_DUVIDOSO · alta")
                .doesNotContain("ORTOGRAFIA");
        assertThat(Files.readString(work.resolve("revisao").resolve("achados.md"), StandardCharsets.UTF_8))
                .contains("ORTOGRAFIA · media");
        assertThat(work.resolve("revisao-letras.md")).exists();
        assertThat(count(work.resolve("revisao").resolve("relatorios"))).isEqualTo(1);
        assertThat(out).contains("trechos que cobrem linha inteira: 0").contains("importar-hinos")
                .contains("Lote: 2 achados em 2 hinos").contains("PALAVRA_COLADA");
        assertThat(Files.readString(work.resolve("revisao-letras.md"), StandardCharsets.UTF_8))
                .contains("| PALAVRA_COLADA | 1 | 0 | 0 | 0 | 1 |");
    }

    @Test
    void segundaExecucaoSemMudancaNaoGravaOutroRelatorio() throws IOException {
        assertThat(run()).isZero();
        assertThat(run()).isZero();

        assertThat(count(work.resolve("revisao").resolve("relatorios"))).isEqualTo(1);
        assertThat(out).contains("sem mudanças desde");
    }

    @Test
    void incorporaOLotePreenchidoEGeraOProximo() throws IOException {
        run();
        String md = Files.readString(lot(), StandardCharsets.UTF_8);
        md = fill(md, "A-0001", "S", "");
        md = fill(md, "A-0002", "S", "");
        Files.writeString(lot(), md, StandardCharsets.UTF_8);

        assertThat(run()).isZero();

        String json = Files.readString(corrections, StandardCharsets.UTF_8);
        assertThat(json).contains("\"hino\": 601").contains("\"hino\": 602").contains("PALAVRA_COLADA")
                .contains("TITULO_DUVIDOSO");
        assertThat(count(work.resolve("revisao").resolve("lotes"))).isEqualTo(1);
        assertThat(out).contains("Decisões incorporadas: 2");
        // o próximo lote é o de confiança média (ortografia), sem o que já foi corrigido
        String next = Files.readString(lot(), StandardCharsets.UTF_8);
        assertThat(next).contains("ORTOGRAFIA · media").doesNotContain("PALAVRA_COLADA");
        assertThat(Files.readString(work.resolve("revisao-letras.md"), StandardCharsets.UTF_8))
                .contains("| PALAVRA_COLADA | 1 | 1 | 0 | 0 | 0 |");
    }

    @Test
    void soIncorporarNaoGeraLote() throws IOException {
        run();
        Files.writeString(lot(), fill(Files.readString(lot(), StandardCharsets.UTF_8), "A-0001", "A", ""),
                StandardCharsets.UTF_8);

        assertThat(run("--so-incorporar")).isZero();

        assertThat(lot()).doesNotExist();
        assertThat(out).contains("Lote: não gerado");
        assertThat(Files.readString(corrections, StandardCharsets.UTF_8)).contains("\"aceitos\": [\n    {");
    }

    @Test
    void formaAntigaVaiParaOArquivoDeFormas() throws IOException {
        run("--confianca=media");
        String md = Files.readString(lot(), StandardCharsets.UTF_8);
        assertThat(md).contains("ORTOGRAFIA");
        int id = md.indexOf("trolim");
        assertThat(id).isPositive();
        String entry = md.substring(md.lastIndexOf("### A-", id), id);
        String number = entry.substring(6, 10);
        Files.writeString(lot(), fill(md, "A-" + number, "F", ""), StandardCharsets.UTF_8);

        assertThat(run("--confianca=media")).isZero();

        assertThat(Files.readString(forms, StandardCharsets.UTF_8)).startsWith("# base\nvossa\n")
                .endsWith("# acrescentadas na revisão\ntrolim\n");
    }

    @Test
    void loteComErroSaiCom1ENaoGravaNada() throws IOException {
        run();
        String md = fill(Files.readString(lot(), StandardCharsets.UTF_8), "A-0001", "Z", "");
        Files.writeString(lot(), md, StandardCharsets.UTF_8);
        String correctionsBefore = Files.readString(corrections, StandardCharsets.UTF_8);
        String formsBefore = Files.readString(forms, StandardCharsets.UTF_8);

        assertThat(run()).isEqualTo(1);

        assertThat(err).contains("A-0001").contains("desconhecido");
        assertThat(Files.readString(lot(), StandardCharsets.UTF_8)).isEqualTo(md);
        assertThat(Files.readString(corrections, StandardCharsets.UTF_8)).isEqualTo(correctionsBefore);
        assertThat(Files.readString(forms, StandardCharsets.UTF_8)).isEqualTo(formsBefore);
        assertThat(count(work.resolve("revisao").resolve("lotes"))).isZero();
    }

    @Test
    void parametroObrigatorioAusenteSaiCom2() {
        assertThat(runRaw("--correcoes=" + corrections, "--formas=" + forms, "--dicionario=" + dictionary))
                .isEqualTo(2);
        assertThat(err).contains("--fonte");
        assertThat(runRaw()).isEqualTo(2);
        assertThat(run("--confianca=quase")).isEqualTo(2);
        assertThat(run("--categoria=NAO_EXISTE")).isEqualTo(2);
        assertThat(work).doesNotExist();
    }

    @Test
    void arquivosComProblemaSaemCom1SemGravarNada() throws IOException {
        Files.writeString(corrections, "{ malformado", StandardCharsets.UTF_8);
        assertThat(run()).isEqualTo(1);
        assertThat(err).contains("JSON inválido");

        Files.writeString(corrections, "{\"versao\":1,\"titulos\":[],\"correcoes\":[],\"aceitos\":[]}",
                StandardCharsets.UTF_8);
        Files.delete(dictionary.resolve("pt_BR.dic"));
        assertThat(run()).isEqualTo(1);
        assertThat(err).contains("Dicionário não encontrado");

        Files.writeString(source, "não é json", StandardCharsets.UTF_8);
        assertThat(run()).isEqualTo(1);
        assertThat(work).doesNotExist();
    }

    @Test
    void filtroPorCategoria() throws IOException {
        assertThat(run("--categoria=TITULO_DUVIDOSO")).isZero();
        String lot = Files.readString(lot(), StandardCharsets.UTF_8);
        assertThat(lot).contains("TITULO_DUVIDOSO").doesNotContain("PALAVRA_COLADA");
        assertThat(out).contains("Lote: 1 achados em 1 hinos");
    }
}
