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
        var result = HymnNormalizer.normalize(hymn(7, " Canto Novo, SIM! ",
                v(1, "linha a1<br>linha a2", "", "linha a3", "linha a4"),
                c("coro 1", "coro 2"),
                v(2, "linha b1", "linha b2"),
                v(3, "linha c1", "linha c2"),
                v(4, "linha d1", "linha d2 \"'", "A.B.C.")));
        var n = (NormalizedHymn) result;
        assertThat(n.hymn().title()).isEqualTo("Canto Novo, SIM!");
        assertThat(n.hymn().blocks()).hasSize(8);
        assertThat(n.hymn().blocks().get(0).lines()).containsExactly("linha a1", "linha a2", "linha a3", "linha a4");
        assertThat(n.hymn().blocks().get(6).lines()).containsExactly("linha d1", "linha d2");
        assertThat(n.hymn().blocks().get(7).type()).isEqualTo(BlockType.CHORUS);
        assertThat(n.authorshipKind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(n.author()).isEqualTo("A.B.C.");
        assertThat(n.notes()).extracting(Note::type).contains("BR", "ASPAS_SOLTAS", "AUTORIA_OWN_LINE");
    }

    @Test
    void autoriaColadaGeraNotaSoComOTextoRemovido() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(13, "Sem coro", v(1, "linha um", "fim do hino. J.Ab.")));
        assertThat(n.authorshipKind()).isEqualTo(AuthorshipKind.GLUED);
        assertThat(n.hymn().blocks()).hasSize(1);
        assertThat(n.notes()).contains(new Note("AUTORIA_GLUED", "J.Ab."));
    }

    @Test
    void estrofeEmbutidaNoCoroViraEstrofeERepeteOCoro() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(9, "Embutido",
                v(1, "um"), c("coro<br>2 dois"), v(3, "tres")));

        assertThat(n.hymn().blocks()).extracting(b -> b.lines().get(0))
                .containsExactly("um", "coro", "dois", "coro", "tres", "coro");
        assertThat(n.notes()).contains(new Note("ESTROFE_RECUPERADA", "2"));
        assertThat(n.notes()).extracting(Note::type).doesNotContain("FALHA_NUMERACAO");
    }

    @Test
    void numeracaoFalhaSemRecuperacaoImportaENota() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(9, "Falho", v(1, "um"), v(3, "tres")));

        assertThat(n.hymn().blocks()).hasSize(2);
        assertThat(n.notes()).extracting(Note::type).contains("FALHA_NUMERACAO");
    }

    @Test
    void blocoQueFicaVazioEDescartadoComNota() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(9, "TITULO", v(1, "a1"), v(2, "", "  ")));
        assertThat(n.hymn().blocks()).hasSize(1);
        assertThat(n.notes()).extracting(Note::type).contains("BLOCO_VAZIO");
    }

    @Test
    void suspeitosVoltam() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(hymn(9, "Guia", v(1, "louvai p ra Deus")));
        assertThat(n.suspects()).extracting(Suspect::rule).containsExactly(SuspectRule.LETRA_SOLTA);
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
