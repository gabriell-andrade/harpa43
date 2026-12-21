package com.adbelem43.harpa.importer.review.spelling;

import com.adbelem43.harpa.importer.review.spelling.Tokenizer.Token;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SpellingCheckerTests {

    private static final Path DIR = Paths.get("src", "test", "resources", "importer", "dicionario-teste");
    private static HunspellDictionary dictionary;

    private final OldForms oldForms = new OldForms(List.of("vossa", "P'ra", "trolim"));
    private final SpellingChecker checker = new SpellingChecker(dictionary, oldForms);

    @BeforeAll
    static void load() throws IOException {
        dictionary = HunspellDictionary.load(DIR.resolve("teste.aff"), DIR.resolve("teste.dic"));
    }

    private List<String> unknown(String line) {
        return checker.unknownWords(line).stream().map(Token::word).toList();
    }

    @Test
    void palavrasDoDicionarioComFlexaoNaoSaoSinalizadas() {
        assertThat(unknown("alfa beta zumbo zumbos laria corações")).isEmpty();
    }

    @Test
    void palavraInexistenteForaDaListaESinalizada() {
        assertThat(unknown("alfa zumblo beta")).containsExactly("zumblo");
    }

    @Test
    void formaAntigaNaoESinalizadaMesmoComMaiusculaOuApostrofoCurvo() {
        assertThat(unknown("vossa Vossa VOSSA p'ra P’ra trolim")).isEmpty();
    }

    @Test
    void maiusculaEMinusculaDoDicionario() {
        assertThat(unknown("Alfa ALFA Beta")).isEmpty();
        assertThat(unknown("Zumblo")).containsExactly("Zumblo");
        assertThat(checker.isKnown("Alfa")).isTrue();
    }

    @Test
    void umaLetraPermitidaENumeroNaoSaoChecados() {
        assertThat(unknown("a e o à é ó A E 3 10")).isEmpty();
        assertThat(unknown("x")).containsExactly("x");
    }

    @Test
    void partesDeHifenSaoChecadasUmaAUma() {
        assertThat(unknown("alfa-beta alfa-zumblo")).containsExactly("zumblo");
    }

    @Test
    void devolvePosicaoENaoMexeEmMaiusculaDoTrecho() {
        var tokens = checker.unknownWords("alfa Zumblo beta");
        assertThat(tokens).hasSize(1);
        assertThat(tokens.get(0).start()).isEqualTo(5);
        assertThat(tokens.get(0).startsWithUppercase()).isTrue();
    }

    @Test
    void bomNosArquivosDoDicionarioEhTolerado(@TempDir Path dir) throws IOException {
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        for (String name : List.of("teste.aff", "teste.dic")) {
            byte[] content = Files.readAllBytes(DIR.resolve(name));
            byte[] withBom = new byte[bom.length + content.length];
            System.arraycopy(bom, 0, withBom, 0, 3);
            System.arraycopy(content, 0, withBom, 3, content.length);
            Files.write(dir.resolve(name), withBom);
        }
        var loaded = HunspellDictionary.load(dir.resolve("teste.aff"), dir.resolve("teste.dic"));
        assertThat(loaded.contains("alfa")).isTrue();
        assertThat(loaded.contains("zumblo")).isFalse();
    }

    @Test
    void dicionarioAusenteDaErro(@TempDir Path dir) {
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> HunspellDictionary.load(dir.resolve("x.aff"), dir.resolve("x.dic")))
                .isInstanceOf(IOException.class).hasMessageContaining("não encontrado");
    }
}
