package com.adbelem43.harpa.importer.review.spelling;

import com.adbelem43.harpa.importer.review.spelling.Tokenizer.Token;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TokenizerTests {

    private static List<String> words(String line) {
        return Tokenizer.tokenize(line).stream().map(Token::word).toList();
    }

    @Test
    void separaPorEspacoEPontuacao() {
        assertThat(words("alfa, beta! (zumbo): laria.")).containsExactly("alfa", "beta", "zumbo", "laria");
    }

    @Test
    void hifenSeparaAsPartes() {
        assertThat(words("dar-lhe-ei alfa-beta")).containsExactly("dar", "lhe", "ei", "alfa", "beta");
    }

    @Test
    void apostrofoEntreLetrasMantemInteira() {
        assertThat(words("p'ra d’Ele alfa")).containsExactly("p'ra", "d’Ele", "alfa");
        assertThat(words("'alfa' beta'")).containsExactly("alfa", "beta");
    }

    @Test
    void numerosENumerosGrudadosSaem() {
        assertThat(words("louvai 3 vezes 10x alfa2 beta")).containsExactly("louvai", "vezes", "beta");
    }

    @Test
    void posicaoNaLinha() {
        var tokens = Tokenizer.tokenize("alfa  beta");
        assertThat(tokens.get(1).start()).isEqualTo(6);
        assertThat(tokens.get(1).end()).isEqualTo(10);
        assertThat(Tokenizer.tokenize("Alfa beta").get(0).startsWithUppercase()).isTrue();
        assertThat(Tokenizer.tokenize("Alfa beta").get(1).startsWithUppercase()).isFalse();
    }

    @Test
    void acentosEMaiusculasAcentuadas() {
        assertThat(words("Ó coração, ÁGUA")).containsExactly("Ó", "coração", "ÁGUA");
    }

    @Test
    void linhaVaziaOuNula() {
        assertThat(words("")).isEmpty();
        assertThat(Tokenizer.tokenize(null)).isEmpty();
        assertThat(words("... --- !!!")).isEmpty();
    }
}
