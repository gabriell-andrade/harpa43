package com.adbelem43.harpa.importer.source;

import com.adbelem43.harpa.importer.FictitiousSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DanielLiberatoReaderTests {

    private final DanielLiberatoReader reader = new DanielLiberatoReader();

    @TempDir
    Path dir;

    private List<SourceHymn> read(FictitiousSource source) {
        return reader.read(source.write(dir.resolve("f.json")));
    }

    private Path file(String content) throws IOException {
        return Files.writeString(dir.resolve("f.json"), content);
    }

    @Test
    void leOs640EmOrdemNumericaIgnorandoOMetadado() {
        var hymns = read(FictitiousSource.complete());

        assertThat(hymns).hasSize(640);
        assertThat(hymns).extracting(SourceHymn::number).startsWith(1, 2, 3).endsWith(640).isSorted();
        assertThat(hymns).allSatisfy(h -> assertThat(h.problems()).isEmpty());
    }

    @Test
    void tiraONumeroDoTituloSemMudarOResto() {
        var hymns = read(FictitiousSource.complete().hymn(3, "3 - GUIA o 3 - Teste", "", "x"));

        assertThat(hymns.get(2).title()).isEqualTo("GUIA o 3 - Teste");
    }

    @Test
    void prefixoAusenteOuDeOutroNumeroViraProblema() {
        var hymns = read(FictitiousSource.complete().hymn(1, "Sem prefixo", "", "x").hymn(2, "3 - Outro", "", "x"));

        assertThat(hymns.get(0).problems()).containsExactly("título sem o prefixo do número do hino");
        assertThat(hymns.get(1).problems()).containsExactly("título sem o prefixo do número do hino");
    }

    @Test
    void coroEntraDepoisDaPrimeiraEstrofeEEstrofesEmOrdemNumerica() {
        var hymns = read(FictitiousSource.complete()
                .hymn(1, "1 - A", "coro", Map.of("10", "dez", "2", "dois", "1", "um")));

        assertThat(hymns.get(0).groups()).extracting(SourceGroup::kind).containsExactly(SourceGroupKind.VERSE,
                SourceGroupKind.CHORUS, SourceGroupKind.VERSE, SourceGroupKind.VERSE);
        assertThat(hymns.get(0).groups()).extracting(SourceGroup::label).containsExactly(1, null, 2, 10);
    }

    @Test
    void coroVazioNaoViraGrupo() {
        var hymns = read(FictitiousSource.complete());

        assertThat(hymns.get(0).groups()).extracting(SourceGroup::kind).containsExactly(SourceGroupKind.VERSE);
    }

    @Test
    void faltandoNumeroOArquivoEInvalido() {
        var source = FictitiousSource.complete().without(5, 600);

        assertThatThrownBy(() -> read(source))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("faltam 2 hino(s)")
                .hasMessageContaining("o primeiro é o 5");
    }

    @Test
    void raizQueNaoEObjetoDaErro() throws IOException {
        Path file = file("[1, 2]");

        assertThatThrownBy(() -> reader.read(file))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("raiz");
    }

    @Test
    void jsonInvalidoInformaPosicaoSemOConteudo() {
        Path file = Paths.get("src", "test", "resources", "importer", "hinos-json-invalido.json");

        assertThatThrownBy(() -> reader.read(file))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("JSON inválido")
                .hasMessageContaining("linha")
                .hasMessageNotContaining("inventada")
                .hasNoCause();
    }

    @Test
    void chaveRepetidaDaErro() throws IOException {
        Path file = file("{\"1\": {}, \"1\": {}}");

        assertThatThrownBy(() -> reader.read(file))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("JSON inválido");
    }

    @Test
    void arquivoAusenteDaErro() {
        assertThatThrownBy(() -> reader.read(dir.resolve("nao-existe.json")))
                .isInstanceOf(SourceReadException.class)
                .hasMessageContaining("Arquivo não encontrado");
    }
}
