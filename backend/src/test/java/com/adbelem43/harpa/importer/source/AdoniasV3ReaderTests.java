package com.adbelem43.harpa.importer.source;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdoniasV3ReaderTests {

    private final AdoniasV3Reader reader = new AdoniasV3Reader();

    private static Path resource(String name) {
        return Paths.get("src", "test", "resources", "importer", name);
    }

    private List<SourceHymn> fictitious() {
        return reader.read(resource("hinos-ficticios.json"));
    }

    @Test
    void leOFicticioComTodosOsRegistros() {
        var hymns = fictitious();
        assertThat(hymns).hasSize(16);
        assertThat(hymns.get(0).number()).isEqualTo(1);
        assertThat(hymns.get(0).title()).isEqualTo("LOUVOR AO REI");
        assertThat(hymns.get(0).problems()).isEmpty();
    }

    @Test
    void mapeiaTiposENumeros() {
        var hymn1 = fictitious().get(0);
        assertThat(hymn1.groups()).extracting(SourceGroup::kind)
                .containsExactly(SourceGroupKind.VERSE, SourceGroupKind.CHORUS, SourceGroupKind.VERSE);
        assertThat(hymn1.groups()).extracting(SourceGroup::label).containsExactly(1, null, 2);
        assertThat(hymn1.groups().get(0).lines()).hasSize(4);
    }

    @Test
    void numNuloEmEstrofeFicaNulo() {
        var hymn3 = fictitious().get(2);
        var last = hymn3.groups().get(hymn3.groups().size() - 1);
        assertThat(last.kind()).isEqualTo(SourceGroupKind.VERSE);
        assertThat(last.label()).isNull();
        assertThat(last.lines()).containsExactly("A.B.");
    }

    @Test
    void naoLimpaNada() {
        var hymn5 = fictitious().get(4);
        assertThat(hymn5.groups().get(0).lines())
                .containsExactly("Linha com quebra<br>no meio", "  Linha   com   espacos  ", "",
                        "Linha final solta \"'");
    }

    @Test
    void tipoDesconhecidoViraProblemaSemDerrubarOResto() {
        var hymns = fictitious();
        var unknown = hymns.stream().filter(h -> h.number() != null && h.number() == 13).findFirst().orElseThrow();
        assertThat(unknown.problems()).hasSize(1);
        assertThat(unknown.problems().get(0)).contains("tipo desconhecido");
        assertThat(unknown.groups()).hasSize(1);
        assertThat(hymns.stream().filter(h -> h.problems().isEmpty())).hasSize(15);
    }

    @Test
    void preservaNumerosForaDaFaixaERepetidos() {
        var numbers = fictitious().stream().map(SourceHymn::number).toList();
        assertThat(numbers).contains(0, 641);
        assertThat(numbers.stream().filter(n -> n == 2)).hasSize(2);
    }

    @Test
    void jsonInvalidoDaErroEmPortugues() {
        assertThatThrownBy(() -> reader.read(resource("hinos-json-invalido.json")))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("JSON inválido")
                .hasMessageContaining("linha");
    }

    @Test
    void raizQueNaoEListaDaErro() {
        assertThatThrownBy(() -> reader.read(resource("hinos-raiz-objeto.json")))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("raiz");
    }

    @Test
    void arquivoAusenteDaErro() {
        assertThatThrownBy(() -> reader.read(resource("nao-existe.json")))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("Arquivo não encontrado");
    }

    @Test
    void camposFaltandoViramProblemas(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("f.json");
        Files.writeString(file, "[{\"title\":\"X\"}, 5, {\"n\":3,\"title\":\"Y\",\"groups\":[{\"type\":\"v\",\"lines\":\"x\"}],\"extra\":1}]");
        var hymns = reader.read(file);
        assertThat(hymns).hasSize(3);
        assertThat(hymns.get(0).problems()).isNotEmpty();
        assertThat(hymns.get(1).problems()).isNotEmpty();
        assertThat(hymns.get(2).number()).isEqualTo(3);
        assertThat(hymns.get(2).problems()).hasSize(1);
    }

    @Test
    void lePortuguesEmUtf8(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("u.json");
        Files.writeString(file, "[{\"n\":1,\"title\":\"CORAÇÃO\",\"groups\":[{\"type\":\"v\",\"num\":1,\"lines\":[\"Ó Senhor, Salvação\"]}]}]");
        var hymn = reader.read(file).get(0);
        assertThat(hymn.title()).isEqualTo("CORAÇÃO");
        assertThat(hymn.groups().get(0).lines()).containsExactly("Ó Senhor, Salvação");
    }
}
