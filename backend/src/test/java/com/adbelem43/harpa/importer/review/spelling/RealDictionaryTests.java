package com.adbelem43.harpa.importer.review.spelling;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

/** Abre o dicionário real do repositório só para confirmar que carrega (com BOM) e conhece palavras comuns. */
class RealDictionaryTests {

    @Test
    void carregaEConheceUmaPalavraComum() throws IOException {
        Path dir = Paths.get("..", "data", "dicionario");
        var dictionary = HunspellDictionary.load(dir.resolve("pt_BR.aff"), dir.resolve("pt_BR.dic"));

        assertThat(dictionary.contains("casa")).isTrue();
        assertThat(dictionary.contains("casas")).isTrue();
        assertThat(dictionary.contains("coração")).isTrue();
        assertThat(dictionary.contains("zzxqkw")).isFalse();

        var checker = new SpellingChecker(dictionary, OldForms.readIfExists(Paths.get("..", "data",
                "formas-antigas.txt")));
        assertThat(checker.isKnown("vós")).isTrue();
        assertThat(checker.unknownWords("casa zzxqkw")).hasSize(1);
    }
}
