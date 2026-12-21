package com.adbelem43.harpa.importer.review.spelling;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OldFormsTests {

    private static final String BASE = "# cabeçalho\nvossa  # trailing\n\n  Mui  \nP'ra\n";

    @Test
    void leComentariosVaziosEMaiusculas(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("f.txt");
        Files.writeString(file, BASE, StandardCharsets.UTF_8);
        OldForms forms = OldForms.readIfExists(file);

        assertThat(forms.size()).isEqualTo(3);
        assertThat(forms.contains("VOSSA")).isTrue();
        assertThat(forms.contains("mui")).isTrue();
        assertThat(forms.contains("p’ra")).isTrue();
        assertThat(forms.contains("cabeçalho")).isFalse();
        assertThat(forms.contains("vossá")).isFalse();
    }

    @Test
    void semArquivoNaoHaFormas(@TempDir Path dir) throws IOException {
        assertThat(OldForms.readIfExists(dir.resolve("nao-existe.txt")).size()).isZero();
    }

    @Test
    void arquivoVersionadoInicialLe() throws IOException {
        OldForms forms = OldForms.readIfExists(Paths.get("..", "data", "formas-antigas.txt"));
        assertThat(forms.contains("vós")).isTrue();
        assertThat(forms.contains("p'ra")).isTrue();
        assertThat(forms.contains("emos")).isTrue();
    }

    @Test
    void acrescentaNaSecaoEmOrdemSemRepetirESemMexerNasLinhas(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("f.txt");
        Files.writeString(file, BASE, StandardCharsets.UTF_8);

        OldForms.addToFile(file, List.of("zumbo", "Alfa", "vossa", "alfa", "trolim"));
        String first = Files.readString(file, StandardCharsets.UTF_8);
        assertThat(first).startsWith(BASE);
        assertThat(first).endsWith("\n# acrescentadas na revisão\nalfa\ntrolim\nzumbo\n");

        OldForms.addToFile(file, List.of("beta", "zumbo"));
        String second = Files.readString(file, StandardCharsets.UTF_8);
        assertThat(second).startsWith(BASE);
        assertThat(second).endsWith("# acrescentadas na revisão\nalfa\nbeta\ntrolim\nzumbo\n");
        assertThat(second.split("# acrescentadas na revisão", -1)).hasSize(2);
        assertThat(second).doesNotContain("\r");
        assertThat(OldForms.readIfExists(file).contains("beta")).isTrue();
    }

    @Test
    void nadaNovoNaoCriaSecaoNemMudaOArquivo(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("f.txt");
        Files.writeString(file, BASE, StandardCharsets.UTF_8);

        OldForms.addToFile(file, List.of("vossa", "MUI"));

        assertThat(Files.readString(file, StandardCharsets.UTF_8)).isEqualTo(BASE);
    }

    @Test
    void criaOArquivoSeNaoExiste(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("novo.txt");
        OldForms.addToFile(file, List.of("beta"));
        assertThat(Files.readString(file, StandardCharsets.UTF_8)).isEqualTo("# acrescentadas na revisão\nbeta\n");
    }
}
