package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GroupMergerTests {

    private static SourceGroup v(Integer label, int n) {
        return new SourceGroup(SourceGroupKind.VERSE, label, lines("v" + label, n));
    }

    private static SourceGroup c(int n) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, lines("c", n));
    }

    private static List<String> lines(String prefix, int n) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(prefix + " linha " + i);
        }
        return out;
    }

    private static List<String> shape(List<SourceGroup> groups) {
        return groups.stream().map(g -> (g.kind() == SourceGroupKind.CHORUS ? "C" : "V") + g.lines().size()).toList();
    }

    @Test
    void corosSeparadosPorLinhaSoltaViramUm() {
        var r = GroupMerger.merge(List.of(v(1, 4), c(2), v(null, 1), c(3), v(2, 4)));
        assertThat(shape(r.groups())).containsExactly("V4", "C6", "V4");
        assertThat(r.notes()).extracting(Note::type).containsExactly("FUSAO_CORO");
    }

    @Test
    void linhaSoltaDepoisDoCoroEhAnexada() {
        var r = GroupMerger.merge(List.of(v(1, 4), c(4), v(null, 1), v(2, 4)));
        assertThat(shape(r.groups())).containsExactly("V4", "C5", "V4");
    }

    @Test
    void duasLinhasSoltasEntreTresCoros() {
        var r = GroupMerger.merge(List.of(v(1, 4), c(2), v(null, 1), c(2), v(null, 1), c(2)));
        assertThat(shape(r.groups())).containsExactly("V4", "C8");
    }

    @Test
    void estrofeSemNumeroForaDeCoroFicaInalterada() {
        var input = List.of(v(1, 4), v(null, 1), v(2, 4));
        var r = GroupMerger.merge(input);
        assertThat(r.groups()).isEqualTo(input);
        assertThat(r.notes()).isEmpty();
    }

    @Test
    void doisCorosSeguidosNaoSaoFundidos() {
        var r = GroupMerger.merge(List.of(v(1, 4), c(2), c(3), v(2, 4)));
        assertThat(shape(r.groups())).containsExactly("V4", "C2", "C3", "V4");
    }

    @Test
    void semGrupoSemNumeroInalterado() {
        var input = List.of(v(1, 4), c(2), v(2, 4));
        assertThat(GroupMerger.merge(input).groups()).isEqualTo(input);
    }
}
