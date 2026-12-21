package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static com.adbelem43.harpa.importer.review.ReviewFixtures.c;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.checker;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.hymnWithChorusError;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.normalize;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.source;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.v;
import static org.assertj.core.api.Assertions.assertThat;

class FindingDetectorTests {

    @Test
    void erroDeCoroGeraUmAchadoSoComAsCopiasDaTela() {
        var n = normalize(hymnWithChorusError(601));
        assertThat(n.hymn().blocks()).hasSize(8);

        List<Finding> findings = FindingDetector.detect(n, null);

        assertThat(findings).hasSize(1);
        Finding f = findings.get(0);
        assertThat(f.category()).isEqualTo(Category.PALAVRA_COLADA);
        assertThat(f.confidence()).isEqualTo(Confidence.ALTA);
        assertThat(f.hymn()).isEqualTo(601);
        assertThat(f.block()).isEqualTo(2);
        assertThat(f.line()).isEqualTo(1);
        assertThat(f.chorus()).isTrue();
        assertThat(f.screenBlocks()).containsExactly(2, 4, 6, 8);
        // a linha tem 3 palavras: o trecho nunca é a linha inteira, então fica só a palavra do problema
        assertThat(f.excerpt()).isEqualTo("zumboLaria");
        assertThat(f.suggestion().text()).isEqualTo("zumbo Laria");
    }

    @Test
    void doisCorosSaoTratadosSeparadamente() {
        var n = normalize(source(602, "DOIS COROS", v(1, "alfa beta alfa"), c("beta zumboLaria alfa"),
                v(2, "alfa alfa beta"), v(3, "beta beta alfa"), c("beta alfa zumboLaria"), v(4, "alfa beta beta")));
        List<Finding> findings = FindingDetector.detect(n, null);
        assertThat(findings).extracting(Finding::block).containsExactly(2, 5);
        assertThat(findings.get(0).screenBlocks()).containsExactly(2, 4);
        assertThat(findings.get(1).screenBlocks()).containsExactly(6, 8);
    }

    @Test
    void versoForaDoCoroMostraBlocoDaTelaSeDiferente() {
        var n = normalize(source(603, "TITULO", v(1, "alfa beta alfa"), c("beta alfa beta"), v(2, "alfa beta alfa"),
                v(3, "alfa zumboLaria beta")));
        Finding f = FindingDetector.detect(n, null).get(0);
        assertThat(f.block()).isEqualTo(4);
        assertThat(f.chorus()).isFalse();
        assertThat(f.screenBlocks()).containsExactly(5);
    }

    @Test
    void estruturaNaoEntraNaLista() {
        var lines = new String[13];
        java.util.Arrays.fill(lines, "alfa beta alfa");
        var n = normalize(source(604, "TITULO", v(1, lines), v(null, "beta alfa beta")));
        assertThat(FindingDetector.detect(n, null)).isEmpty();
    }

    @Test
    void tituloDuvidosoViraAchadoEFicaResolvidoComCorrecaoAplicada() {
        var plain = normalize(source(605, "GUIA-ME P'RA SEMPRE, SENHOR", v(1, "alfa beta alfa")));
        assertThat(plain.titleDoubts()).isNotEmpty();
        List<Finding> findings = FindingDetector.detect(plain, null);
        assertThat(findings).hasSize(1);
        Finding t = findings.get(0);
        assertThat(t.isTitle()).isTrue();
        assertThat(t.block()).isZero();
        assertThat(t.detail()).isEqualTo("GUIA-ME P'RA SEMPRE, SENHOR");
        assertThat(t.suggestion().text()).isEqualTo(plain.hymn().title());

        var corrected = normalize(source(605, "GUIA-ME P'RA SEMPRE, SENHOR", v(1, "alfa beta alfa")),
                new Corrections(List.of(new TitleCorrection(605, plain.hymn().title(), plain.hymn().title(), null,
                        null)), List.of(), List.of()));
        assertThat(FindingDetector.detect(corrected, null)).isEmpty();
    }

    @Test
    void ortografiaComConfiancaPorMaiusculaEFormaAntiga() throws IOException {
        var checker = checker(new OldForms(List.of("vossa")));
        var n = normalize(source(606, "TITULO", v(1, "alfa trolim beta", "alfa beta Trolim", "Trolim alfa beta",
                "alfa vossa beta")));
        List<Finding> findings = FindingDetector.detect(n, checker);

        assertThat(findings).extracting(Finding::category).containsOnly(Category.ORTOGRAFIA);
        assertThat(findings).extracting(Finding::line).containsExactly(1, 2, 3);
        assertThat(findings).extracting(Finding::confidence)
                .containsExactly(Confidence.MEDIA, Confidence.BAIXA, Confidence.MEDIA);
        assertThat(findings.get(0).suggestion()).isNull();
    }

    @Test
    void nenhumTrechoCobreALinhaInteira() throws IOException {
        var checker = checker(OldForms.empty());
        String l1 = "alfa trolim beta alfa";
        String l2 = "beta zumboLaria alfa";
        String l3 = "trolim";
        var n = normalize(source(607, "TITULO", v(1, l1, l2, l3)));
        for (Finding f : FindingDetector.detect(n, checker)) {
            assertThat(f.excerpt()).isNotEqualTo(l1).isNotEqualTo(l2);
            assertThat(f.excerpt().split("\\s+").length).isLessThanOrEqualTo(3);
        }
    }

    @Test
    void achadoDepoisDeCorrecaoDesaparece() {
        var corrections = new Corrections(List.of(), List.of(
                new TextCorrection(601, 2, 1, "zumboLaria", "zumbo Laria", 1, null, null)), List.of());
        var n = normalize(hymnWithChorusError(601), corrections);
        assertThat(FindingDetector.detect(n, null)).isEmpty();
    }
}
