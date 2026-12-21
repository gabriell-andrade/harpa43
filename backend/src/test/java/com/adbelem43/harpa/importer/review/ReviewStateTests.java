package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.Corrections.Accepted;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.review.ReviewState.Row;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static com.adbelem43.harpa.importer.review.ReviewFixtures.checker;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.normalize;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.source;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.v;
import static org.assertj.core.api.Assertions.assertThat;

class ReviewStateTests {

    private static Row row(ReviewState.State state, Category category) {
        return state.rows().stream().filter(r -> r.category() == category).findFirst().orElseThrow();
    }

    @Test
    void brutosCorrigidosAceitosFormasAntigasEPendentes() throws IOException {
        var src = source(601, "TITULO", v(1, "alfa beta alfaBeta gama", "alfa trolim beta", "alfa tolim beta"));
        var corrections = new Corrections(List.of(),
                List.of(new TextCorrection(601, 1, 1, "alfaBeta", "alfa beta", 1, null, null)),
                List.of(new Accepted(601, 1, 3, "ORTOGRAFIA", "tolim", null)));
        var bare = checker(OldForms.empty());
        var full = checker(new OldForms(List.of("trolim")));

        var state = ReviewState.compute(List.of(normalize(src)), List.of(normalize(src, corrections)), corrections,
                bare, full);

        var colada = row(state, Category.PALAVRA_COLADA);
        assertThat(colada).isEqualTo(new Row(Category.PALAVRA_COLADA, 1, 1, 0, 0, 0));
        // ortografia: alfaBeta (corrigida), gama (pendente), trolim (forma antiga), tolim (aceita)
        var spelling = row(state, Category.ORTOGRAFIA);
        assertThat(spelling).isEqualTo(new Row(Category.ORTOGRAFIA, 4, 1, 1, 1, 1));
        for (Row r : state.rows()) {
            assertThat(r.raw()).as(r.category().name())
                    .isEqualTo(r.corrected() + r.accepted() + r.oldForms() + r.pending());
        }
        assertThat(state.pending()).hasSize(1);
        assertThat(state.pending().get(0).problem()).isEqualTo("gama");
        assertThat(state.accepted()).hasSize(1);
    }

    @Test
    void semCorrecoesNadaECorrigido() throws IOException {
        var src = source(601, "TITULO", v(1, "alfa beta zumboLaria"));
        var bare = checker(OldForms.empty());
        var state = ReviewState.compute(List.of(normalize(src)), List.of(normalize(src)), Corrections.empty(), bare,
                bare);
        assertThat(row(state, Category.PALAVRA_COLADA)).isEqualTo(new Row(Category.PALAVRA_COLADA, 1, 0, 0, 0, 1));
        assertThat(state.rows().stream().mapToLong(Row::corrected).sum()).isZero();
    }

    @Test
    void aceitoCujoTrechoNaoBateMaisVoltaComoPendente() throws IOException {
        var src = source(601, "TITULO", v(1, "alfa beta alfa", "alfa tolim beta"));
        var accepted = new Corrections(List.of(), List.of(),
                List.of(new Accepted(601, 1, 2, "ORTOGRAFIA", "outra-coisa", null)));
        var bare = checker(OldForms.empty());
        var state = ReviewState.compute(List.of(normalize(src)), List.of(normalize(src)), accepted, bare, bare);
        assertThat(state.accepted()).isEmpty();
        assertThat(state.pending()).hasSize(1);
    }

    @Test
    void selecaoDoLoteFiltraConfiancaCategoriaELimiteDeHinos() throws IOException {
        var full = checker(OldForms.empty());
        var hymns = List.of(
                normalize(source(601, "TITULO", v(1, "alfa beta zumboLaria gama"))),
                normalize(source(602, "TITULO", v(1, "alfa beta zumboLaria alfa"))),
                normalize(source(603, "TITULO", v(1, "alfa beta zumboLaria alfa"))));
        var state = ReviewState.compute(hymns, hymns, Corrections.empty(), full, full);

        // sem filtro: a confiança mais alta com pendência (alta: palavra colada), 2 hinos
        var lot = ReviewState.selectLot(state.pending(), 2, null, null);
        assertThat(lot).extracting(Finding::hymn).containsOnly(601, 602);
        assertThat(lot).extracting(Finding::category).containsOnly(Category.PALAVRA_COLADA);

        var all = ReviewState.selectLot(state.pending(), 1, "todas", null);
        assertThat(all).extracting(Finding::hymn).containsOnly(601);
        assertThat(all).extracting(Finding::category).contains(Category.PALAVRA_COLADA, Category.ORTOGRAFIA);

        var medium = ReviewState.selectLot(state.pending(), 50, "media", Category.ORTOGRAFIA);
        assertThat(medium).extracting(Finding::confidence).containsOnly(Confidence.MEDIA);
        assertThat(ReviewState.selectLot(state.pending(), 50, "alta", Category.ORTOGRAFIA)).isEmpty();
    }
}
