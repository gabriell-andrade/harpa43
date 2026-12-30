package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.source.SourceReadException;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;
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

/** Leitura do CSV da fonte anterior e comparação de estrutura. */
class StructureTests {

    @TempDir
    Path dir;

    private static HymnBlock verse(String line) {
        return new HymnBlock(BlockType.VERSE, List.of(line));
    }

    private static HymnBlock chorus(String line) {
        return new HymnBlock(BlockType.CHORUS, List.of(line));
    }

    @Test
    void leOCsvComCrlf() {
        var baseline = StructureBaseline.read(FictitiousSource.writeBaseline(dir.resolve("a.csv"), "7;4;2"));

        assertThat(baseline).hasSize(640).containsEntry(7, new Structure(4, 2)).containsEntry(1, new Structure(1, 0));
    }

    @Test
    void csvVersionadoTemOs640Hinos() {
        var baseline = StructureBaseline.read(Paths.get("..", "data", "estrutura-fonte-anterior.csv"));

        assertThat(baseline).hasSize(640);
        assertThat(baseline.values().stream().filter(s -> s.choruses() == 0)).hasSize(208);
        assertThat(baseline.values().stream().filter(s -> s.choruses() > 1)).hasSize(8);
    }

    @Test
    void csvInvalidoDaErroSemOConteudo() throws IOException {
        Path semCabecalho = Files.writeString(dir.resolve("b.csv"), "1;1;0\n");
        Path linhaRuim = Files.writeString(dir.resolve("c.csv"), "numero;estrofes;coros\nconteudo;x;y\n");
        Path incompleto = Files.writeString(dir.resolve("d.csv"), "numero;estrofes;coros\n1;1;0\n");

        assertThatThrownBy(() -> StructureBaseline.read(semCabecalho)).isInstanceOf(SourceReadException.class)
                .hasMessageContaining("cabeçalho");
        assertThatThrownBy(() -> StructureBaseline.read(linhaRuim)).hasMessageContaining("linha 2")
                .hasMessageNotContaining("conteudo");
        assertThatThrownBy(() -> StructureBaseline.read(incompleto)).hasMessageContaining("há 1");
        assertThatThrownBy(() -> StructureBaseline.read(dir.resolve("nao.csv")))
                .hasMessageContaining("não encontrado");
    }

    @Test
    void listaSoOsHinosQueMudaramContandoCorosDistintos() {
        var same = new Hymn(1, "A", List.of(verse("a"), chorus("c"), verse("b"), chorus("c")));
        var fewerChoruses = new Hymn(2, "B", List.of(verse("a"), chorus("c"), verse("b"), chorus("c")));
        var baseline = Map.of(1, new Structure(2, 1), 2, new Structure(2, 2));

        assertThat(StructureComparison.compare(baseline, List.of(fewerChoruses, same)))
                .containsExactly(new StructureComparison.Change(2, new Structure(2, 2), new Structure(2, 1)));
    }
}
