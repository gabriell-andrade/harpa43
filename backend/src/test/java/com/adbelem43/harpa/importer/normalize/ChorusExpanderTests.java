package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.HymnBlock;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChorusExpanderTests {

    @org.junit.jupiter.api.Test
    void expandWithOriginApontaCadaCopiaDoCoroParaOMesmoGrupo() {
        var groups = List.of(
                new SourceGroup(SourceGroupKind.VERSE, 1, List.of("a")),
                new SourceGroup(SourceGroupKind.CHORUS, null, List.of("c")),
                new SourceGroup(SourceGroupKind.VERSE, 2, List.of("b")),
                new SourceGroup(SourceGroupKind.VERSE, 3, List.of("d")),
                new SourceGroup(SourceGroupKind.VERSE, 4, List.of("e")));
        var expanded = ChorusExpander.expandWithOrigin(groups);
        assertThat(expanded.blocks()).hasSize(8);
        assertThat(expanded.origins()).containsExactly(0, 1, 2, 1, 3, 1, 4, 1);
        assertThat(ChorusExpander.expand(groups)).isEqualTo(expanded.blocks());
    }


    private static SourceGroup v(int n) {
        return new SourceGroup(SourceGroupKind.VERSE, n, List.of("estrofe " + n));
    }

    private static SourceGroup c(String name) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, List.of("coro " + name));
    }

    /** Ex.: "v1 cA v2" (V = estrofe, C = coro). */
    private static String seq(List<HymnBlock> blocks) {
        return blocks.stream()
                .map(b -> (b.type() == BlockType.VERSE ? "v" : "c") + b.lines().get(0).replaceAll("^\\D+", "")
                        .replaceAll("^coro ", ""))
                .reduce((a, b) -> a + " " + b).orElse("");
    }

    private static String seq(SourceGroup... groups) {
        return ChorusExpander.expand(List.of(groups)).stream()
                .map(b -> b.lines().get(0).replace("estrofe ", "v").replace("coro ", "c"))
                .reduce((a, b) -> a + " " + b).orElse("");
    }

    @Test
    void formaDoHino7GeraOitoBlocosAlternados() {
        var blocks = ChorusExpander.expand(List.of(v(1), c("A"), v(2), v(3), v(4)));
        assertThat(blocks).hasSize(8);
        assertThat(blocks).extracting(HymnBlock::type).containsExactly(
                BlockType.VERSE, BlockType.CHORUS, BlockType.VERSE, BlockType.CHORUS,
                BlockType.VERSE, BlockType.CHORUS, BlockType.VERSE, BlockType.CHORUS);
    }

    @Test
    void semCoroSoEstrofes() {
        assertThat(seq(v(1), v(2))).isEqualTo("v1 v2");
    }

    @Test
    void doisCoros() {
        assertThat(seq(v(1), c("A"), v(2), v(3), c("B"), v(4))).isEqualTo("v1 cA v2 cA v3 cB v4 cB");
    }

    @Test
    void formaDoHino32() {
        assertThat(seq(v(1), c("A"), v(2), v(3), v(4), v(5), c("B")))
                .isEqualTo("v1 cA v2 cA v3 cA v4 cA v5 cB");
    }

    @Test
    void coroAntesDaPrimeiraEstrofe() {
        assertThat(seq(c("A"), v(1), v(2))).isEqualTo("cA v1 cA v2 cA");
    }

    @Test
    void coroSoNoFim() {
        assertThat(seq(v(1), v(2), c("A"))).isEqualTo("v1 v2 cA");
    }

    @Test
    void doisCorosSeguidos() {
        assertThat(seq(v(1), c("A"), c("B"), v(2))).isEqualTo("v1 cA cB v2 cB");
    }

    @Test
    void listaVazia() {
        assertThat(ChorusExpander.expand(List.of())).isEmpty();
    }
}
