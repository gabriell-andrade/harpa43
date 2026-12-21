package com.adbelem43.harpa.importer.correction;

import com.adbelem43.harpa.importer.correction.Corrections.Accepted;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorrectionsFileTests {

    private static final String VALID = """
            {
              "versao": 1,
              "titulos": [
                { "hino": 601, "de": "Titulo Hoje", "para": "Titulo Final", "motivo": "TITULO_DUVIDOSO", "lote": "L1" }
              ],
              "correcoes": [
                { "hino": 602, "bloco": 2, "linha": 3, "de": "zumboLaria", "para": "zumbo Laria", "ocorrencia": 2 },
                { "hino": 601, "bloco": 1, "linha": 1, "de": "ab", "para": "a b" }
              ],
              "aceitos": [
                { "hino": 601, "bloco": 1, "linha": 1, "categoria": "ORTOGRAFIA", "trecho": "trolim" }
              ]
            }
            """;

    private static void assertMalformed(String json, String messagePart) {
        assertThatThrownBy(() -> CorrectionsFile.parse(json, "x.json"))
                .isInstanceOf(CorrectionsFileException.class)
                .hasMessageContaining(messagePart);
    }

    @Test
    void lePadraoDeOcorrenciaEOpcionais() {
        Corrections c = CorrectionsFile.parse(VALID, "x.json");
        assertThat(c.titles()).containsExactly(new TitleCorrection(601, "Titulo Hoje", "Titulo Final",
                "TITULO_DUVIDOSO", "L1"));
        assertThat(c.corrections()).containsExactly(
                new TextCorrection(602, 2, 3, "zumboLaria", "zumbo Laria", 2, null, null),
                new TextCorrection(601, 1, 1, "ab", "a b", 1, null, null));
        assertThat(c.accepted()).containsExactly(new Accepted(601, 1, 1, "ORTOGRAFIA", "trolim", null));
        assertThat(c.forHymn(601).corrections()).hasSize(1);
    }

    @Test
    void arquivoVersionadoVazioLe() {
        Corrections c = CorrectionsFile.read(Paths.get("..", "data", "correcoes.json"));
        assertThat(c.isEmpty()).isTrue();
    }

    @Test
    void malformados() {
        assertMalformed("{ nao eh json", "JSON inválido");
        assertMalformed("[]", "raiz");
        assertMalformed("{\"titulos\":[],\"correcoes\":[],\"aceitos\":[]}", "versao");
        assertMalformed("{\"versao\":2,\"titulos\":[],\"correcoes\":[],\"aceitos\":[]}", "versao");
        assertMalformed("{\"versao\":1,\"titulos\":[],\"aceitos\":[]}", "\"correcoes\"");
        assertMalformed("{\"versao\":1,\"titulos\":[],\"correcoes\":[],\"aceitos\":[],\"x\":1}", "desconhecido");
        String head = "{\"versao\":1,\"titulos\":[],\"aceitos\":[],\"correcoes\":[";
        assertMalformed(head + "{\"hino\":601,\"bloco\":1,\"linha\":1,\"de\":\"a\"}]}", "\"para\"");
        assertMalformed(head + "{\"hino\":0,\"bloco\":1,\"linha\":1,\"de\":\"a\",\"para\":\"b\"}]}", "fora de 1..640");
        assertMalformed(head + "{\"hino\":641,\"bloco\":1,\"linha\":1,\"de\":\"a\",\"para\":\"b\"}]}", "fora de");
        assertMalformed(head + "{\"hino\":601,\"bloco\":0,\"linha\":1,\"de\":\"a\",\"para\":\"b\"}]}", "\"bloco\"");
        assertMalformed(head + "{\"hino\":601,\"bloco\":1,\"linha\":1,\"de\":\"\",\"para\":\"b\"}]}", "vazio");
        assertMalformed(head + "{\"hino\":\"601\",\"bloco\":1,\"linha\":1,\"de\":\"a\",\"para\":\"b\"}]}", "inteiro");
        assertMalformed(head + "{\"hino\":601,\"bloco\":1,\"linha\":1,\"de\":\"a\",\"para\":\"b\",\"ocorencia\":2}]}",
                "desconhecido");
    }

    @Test
    void arquivoInexistenteDaErroMasReadIfExistsDevolveVazio(@TempDir Path dir) {
        Path missing = dir.resolve("nao-existe.json");
        assertThatThrownBy(() -> CorrectionsFile.read(missing)).isInstanceOf(CorrectionsFileException.class);
        assertThat(CorrectionsFile.readIfExists(missing).isEmpty()).isTrue();
    }

    @Test
    void escritaEstavelOrdenadaEIdaEVolta(@TempDir Path dir) throws Exception {
        Corrections c = new Corrections(
                List.of(new TitleCorrection(610, "B", "C", null, null), new TitleCorrection(601, "A", "A2", "m", "L")),
                List.of(new TextCorrection(602, 2, 1, "x", "y", 1, null, null),
                        new TextCorrection(601, 3, 1, "x", "y z", 1, null, null),
                        new TextCorrection(601, 1, 5, "qq", "q q", 2, "PALAVRA_COLADA", "L"),
                        new TextCorrection(601, 1, 5, "r", "s", 1, null, null)),
                List.of(new Accepted(603, 1, 1, "ORTOGRAFIA", "\"aspas\"", "L")));
        Path file = dir.resolve("correcoes.json");
        CorrectionsFile.write(file, c);
        String text = Files.readString(file, StandardCharsets.UTF_8);
        assertThat(text).doesNotContain("\r").endsWith("}\n").doesNotStartWith("\uFEFF");
        assertThat(text.indexOf("\"hino\": 601, \"de\": \"A\"")).isLessThan(text.indexOf("\"hino\": 610"));
        // ordem por hino, bloco e linha; na mesma linha, a ordem relativa é mantida
        assertThat(text.indexOf("\"de\": \"qq\"")).isLessThan(text.indexOf("\"de\": \"r\""));
        assertThat(text.indexOf("\"de\": \"r\"")).isLessThan(text.indexOf("\"bloco\": 3"));
        assertThat(text.indexOf("\"bloco\": 3")).isLessThan(text.indexOf("\"hino\": 602"));
        Corrections back = CorrectionsFile.read(file);
        assertThat(back.corrections()).hasSize(4);
        assertThat(back.accepted()).containsExactly(new Accepted(603, 1, 1, "ORTOGRAFIA", "\"aspas\"", "L"));
        // gravar de novo o que foi lido dá exatamente o mesmo texto
        assertThat(CorrectionsFile.render(back)).isEqualTo(text);
        assertThat(Files.exists(dir.resolve("correcoes.json.tmp"))).isFalse();
    }

    @Test
    void vazioRenderizaListasVazias() {
        assertThat(CorrectionsFile.render(Corrections.empty())).isEqualTo(
                "{\n  \"versao\": 1,\n  \"titulos\": [],\n  \"correcoes\": [],\n  \"aceitos\": []\n}\n");
    }
}
