package com.adbelem43.harpa.importer.text;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExcerptTests {

    private static final String LINE = "alfa beta gama delta epsilon zeta";

    private static int at(String line, String part) {
        return line.indexOf(part);
    }

    @Test
    void palavraDoMeioGanhaUmaPalavraDeCadaLado() {
        Excerpt e = Excerpt.of(LINE, at(LINE, "delta"), at(LINE, "delta") + 5);
        assertThat(e.text()).isEqualTo("gama delta epsilon");
        assertThat(e.start()).isEqualTo(at(LINE, "gama"));
        assertThat(e.end()).isEqualTo(at(LINE, "epsilon") + 7);
    }

    @Test
    void naPontaSoTemContextoDeUmLado() {
        assertThat(Excerpt.text(LINE, 0, 4)).isEqualTo("alfa beta");
        int z = at(LINE, "zeta");
        assertThat(Excerpt.text(LINE, z, z + 4)).isEqualTo("epsilon zeta");
    }

    @Test
    void nuncaDevolveALinhaInteira() {
        String line = "alfa beta gama";
        assertThat(Excerpt.text(line, 5, 9)).isNotEqualTo(line).isEqualTo("beta");
        assertThat(Excerpt.text("alfa beta", 0, 4)).isEqualTo("alfa");
        // o problema ocupa a linha toda: sobra a primeira palavra... nunca a linha
        assertThat(Excerpt.text(line, 0, line.length())).isNotEqualTo(line);
    }

    @Test
    void linhaDeUmaPalavraSoDevolveAPalavra() {
        assertThat(Excerpt.text("aleluia", 0, 3)).isEqualTo("aleluia");
    }

    @Test
    void respeitaOLimiteDe3PalavrasE40Caracteres() {
        String line = "umpalavramuitogrande doispalavramuitogrande tresmuitogrande quatropalavra fim";
        Excerpt e = Excerpt.of(line, at(line, "tresmuitogrande"), at(line, "tresmuitogrande") + 3);
        assertThat(e.text().length()).isLessThanOrEqualTo(Excerpt.MAX_CHARS);
        assertThat(e.text().split("\\s+").length).isLessThanOrEqualTo(Excerpt.MAX_WORDS);
        assertThat(e.text()).contains("tresmuitogrande");
        String many = "a1 b2 c3 d4 e5 f6 g7 h8";
        assertThat(Excerpt.text(many, 0, many.length()).split(" ").length).isLessThanOrEqualTo(3);
    }

    @Test
    void ocorrenciaContaAsRepeticoesDoTrecho() {
        String line = "ola mundo ola mundo ola mundo fim";
        Excerpt first = Excerpt.of(line, 0, 3);
        Excerpt second = Excerpt.of(line, 10, 13);
        assertThat(first.text()).isEqualTo("ola mundo");
        assertThat(first.occurrence()).isEqualTo(1);
        assertThat(second.text()).isEqualTo("mundo ola mundo");
        assertThat(second.occurrence()).isEqualTo(1);
        Excerpt third = Excerpt.of("xx yy xx yy xx yy zz", 6, 8);
        assertThat(third.text()).isEqualTo("yy xx yy");
        String again = "pa pa pa pa pa pa";
        Excerpt mid = Excerpt.of(again, 6, 8);
        assertThat(again.indexOf(mid.text(), mid.start())).isEqualTo(mid.start());
        assertThat(mid.occurrence()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void linhaEmBrancoDevolveTextoVazio() {
        assertThat(Excerpt.text("   ", 0, 0)).isEmpty();
        assertThat(Excerpt.text(null, 0, 0)).isEmpty();
    }

    @Test
    void diferencaMostraSoOQueMudou() {
        var d = Excerpt.difference("alfa beta zumboLaria gama delta epsilon",
                "alfa beta zumbo Laria gama delta epsilon");
        assertThat(d.before().text()).isEqualTo("beta zumboLaria gama");
        assertThat(d.after().text()).isEqualTo("beta zumbo Laria");
    }

    @Test
    void diferencaDeLinhasIguaisEhNula() {
        assertThat(Excerpt.difference("igual aqui", "igual aqui")).isNull();
    }

    @Test
    void diferencaComRemocaoNoFim() {
        var d = Excerpt.difference("fim do canto sem coro. J.Ab.", "fim do canto sem coro.");
        assertThat(d.before().text()).doesNotContain("fim do canto");
        assertThat(d.after().text()).isNotEqualTo("fim do canto sem coro.");
    }
}
