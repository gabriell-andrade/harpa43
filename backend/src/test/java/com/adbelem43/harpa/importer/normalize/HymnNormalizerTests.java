package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import com.adbelem43.harpa.importer.source.SourceHymn;
import com.adbelem43.harpa.model.BlockType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HymnNormalizerTests {

    private static SourceGroup v(Integer label, String... lines) {
        return new SourceGroup(SourceGroupKind.VERSE, label, List.of(lines));
    }

    private static SourceGroup c(String... lines) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, List.of(lines));
    }

    private static SourceHymn hymn(Integer number, String title, SourceGroup... groups) {
        return new SourceHymn(number, title, List.of(groups), List.of());
    }

    @Test
    void formaDoHino7ComAutoriaTituloELimpeza() {
        var result = HymnNormalizer.normalize(hymn(7, "CRISTO CURA, SIM!",
                v(1, "linha a1<br>linha a2", "", "linha a3", "linha a4"),
                c("coro 1", "coro 2"),
                v(2, "linha b1", "linha b2"),
                v(3, "linha c1", "linha c2"),
                v(4, "linha d1", "linha d2 \"'", "A.B.C.")));
        var n = (NormalizedHymn) result;
        assertThat(n.hymn().title()).isEqualTo("Cristo Cura, Sim!");
        assertThat(n.hymn().blocks()).hasSize(8);
        assertThat(n.hymn().blocks().get(0).lines()).containsExactly("linha a1", "linha a2", "linha a3", "linha a4");
        assertThat(n.hymn().blocks().get(6).lines()).containsExactly("linha d1", "linha d2");
        assertThat(n.hymn().blocks().get(7).type()).isEqualTo(BlockType.CHORUS);
        assertThat(n.authorshipKind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(n.author()).isEqualTo("A.B.C.");
        assertThat(n.notes()).extracting(Note::type).contains("BR", "ASPAS_SOLTAS", "AUTORIA_OWN_LINE");
        assertThat(n.originalTitle()).isEqualTo("CRISTO CURA, SIM!");
    }

    @Test
    void autoriaColadaGeraNotaComAntesEDepois() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(13, "SEM CORO", v(1, "linha um", "fim do hino. J.Ab.")));
        assertThat(n.authorshipKind()).isEqualTo(AuthorshipKind.GLUED);
        assertThat(n.hymn().blocks()).hasSize(1);
        assertThat(n.notes()).anySatisfy(note -> {
            assertThat(note.type()).isEqualTo("AUTORIA_GLUED");
            assertThat(note.detail()).isEqualTo("fim do hino. J.Ab. => fim do hino.");
        });
    }

    @Test
    void fusaoDeCoroAparecemNasNotas() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(50, "TITULO",
                v(1, "a1"), c("c1"), v(null, "solta"), c("c2"), v(2, "b1")));
        assertThat(n.notes()).extracting(Note::type).contains("FUSAO_CORO");
        assertThat(n.hymn().blocks().get(1).lines()).containsExactly("c1", "solta", "c2");
    }

    @Test
    void blocoQueFicaVazioEDescartadoComNota() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(9, "TITULO", v(1, "a1"), v(2, "", "  ")));
        assertThat(n.hymn().blocks()).hasSize(1);
        assertThat(n.notes()).extracting(Note::type).contains("BLOCO_VAZIO");
    }

    @Test
    void suspeitosEDuvidasDeTituloVoltam() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(9, "GUIA-ME", v(1, "louvai p ra Deus")));
        assertThat(n.suspects()).extracting(Suspect::rule).containsExactly(SuspectRule.LETRA_SOLTA);
        assertThat(n.titleDoubts()).contains("tem hífen");
    }

    @Test
    void rejeicoes() {
        assertThat(HymnNormalizer.normalize(hymn(0, "T", v(1, "a")))).isInstanceOf(Rejection.class);
        assertThat(HymnNormalizer.normalize(hymn(641, "T", v(1, "a")))).isInstanceOf(Rejection.class);
        assertThat(HymnNormalizer.normalize(hymn(null, "T", v(1, "a")))).isInstanceOf(Rejection.class);
        var semTitulo = (Rejection) HymnNormalizer.normalize(hymn(5, "  ", v(1, "a")));
        assertThat(semTitulo.reason()).isEqualTo("sem título");
        assertThat(((Rejection) HymnNormalizer.normalize(hymn(5, "T", c("a")))).reason())
                .isEqualTo("sem nenhuma estrofe");
        assertThat(((Rejection) HymnNormalizer.normalize(hymn(5, "T", v(1, "", " ")))).reason())
                .isEqualTo("sem nenhuma estrofe");
        var comProblema = new SourceHymn(5, "T", List.of(v(1, "a")), List.of("tipo desconhecido: x"));
        assertThat(HymnNormalizer.normalize(comProblema)).isInstanceOf(Rejection.class);
    }
}
