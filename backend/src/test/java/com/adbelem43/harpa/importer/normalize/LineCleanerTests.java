package com.adbelem43.harpa.importer.normalize;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LineCleanerTests {

    private static List<String> clean(String... lines) {
        return LineCleaner.clean(List.of(lines)).lines();
    }

    @Test
    void brViraQuebraDeLinha() {
        assertThat(clean("a<br>b")).containsExactly("a", "b");
        assertThat(clean("a<BR />b")).containsExactly("a", "b");
        assertThat(clean("a<br/>b")).containsExactly("a", "b");
    }

    @Test
    void removeOutrasTags() {
        var result = LineCleaner.clean(List.of("<i>a</i>"));
        assertThat(result.lines()).containsExactly("a");
        assertThat(result.notes()).extracting(Note::type).contains("TAG");
    }

    @Test
    void decodificaEntidades() {
        assertThat(clean("a&nbsp;b &amp; c &quot;d&quot; &#39;e")).containsExactly("a b & c \"d\" 'e");
    }

    @Test
    void normalizaEspacos() {
        assertThat(clean("  a   b  ")).containsExactly("a b");
        assertThat(clean("a\tb\u00A0c")).containsExactly("a b c");
    }

    @Test
    void descartaLinhasVazias() {
        assertThat(clean("a", "", "  ", "b")).containsExactly("a", "b");
    }

    @Test
    void controleViraEspaco() {
        assertThat(clean("a\u0000b")).containsExactly("a b");
    }

    @Test
    void aspasSoltasNoFimSaemComNota() {
        var result = LineCleaner.clean(List.of("Fim! \"'"));
        assertThat(result.lines()).containsExactly("Fim!");
        assertThat(result.notes()).extracting(Note::type).contains("ASPAS_SOLTAS");
    }

    @Test
    void aspasColadasNaPalavraFicam() {
        var result = LineCleaner.clean(List.of("Disse: \"vem\""));
        assertThat(result.lines()).containsExactly("Disse: \"vem\"");
        assertThat(result.notes()).isEmpty();
    }

    @Test
    void naoMudaMaiusculasNemCorrigeTexto() {
        assertThat(clean("LOUVAI p ra o Rei")).containsExactly("LOUVAI p ra o Rei");
    }

    @Test
    void listaQueFicaVaziaViraListaVazia() {
        assertThat(clean("", "  ", "<br>")).isEmpty();
        assertThat(LineCleaner.clean(List.of()).lines()).isEmpty();
        assertThat(LineCleaner.clean(null).lines()).isEmpty();
    }
}
