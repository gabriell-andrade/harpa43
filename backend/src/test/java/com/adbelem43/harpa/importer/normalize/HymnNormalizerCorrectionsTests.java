package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import com.adbelem43.harpa.importer.source.SourceHymn;
import com.adbelem43.harpa.model.BlockType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HymnNormalizerCorrectionsTests {

    private static SourceGroup v(Integer label, String... lines) {
        return new SourceGroup(SourceGroupKind.VERSE, label, List.of(lines));
    }

    private static SourceGroup c(String... lines) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, List.of(lines));
    }

    private static SourceHymn hymn(int number, String title, SourceGroup... groups) {
        return new SourceHymn(number, title, List.of(groups), List.of());
    }

    private static TextCorrection fix(int hymn, int block, int line, String from, String to) {
        return new TextCorrection(hymn, block, line, from, to, 1, null, null);
    }

    private static Corrections text(TextCorrection... list) {
        return new Corrections(List.of(), List.of(list), List.of());
    }

    /** Estrutura do hino 7: v c v v v, o coro vira 4 cópias. */
    private static SourceHymn like7() {
        return hymn(601, "TITULO FICTICIO", v(1, "estrofe um"), c("coro zumboLaria aqui", "coro dois"),
                v(2, "estrofe dois"), v(3, "estrofe tres"), v(4, "estrofe quatro"));
    }

    @Test
    void erroDeCoroUmaVezNosSuspeitosECorrecaoVaiParaTodasAsCopias() {
        var plain = (NormalizedHymn) HymnNormalizer.normalize(like7());
        assertThat(plain.suspects()).extracting(Suspect::rule).containsExactly(SuspectRule.PALAVRA_COLADA);
        assertThat(plain.suspectsBefore()).isEqualTo(plain.suspects());
        assertThat(plain.hymn().blocks()).hasSize(8);

        var n = (NormalizedHymn) HymnNormalizer.normalize(like7(),
                text(fix(601, 2, 1, "zumboLaria", "zumbo Laria")));
        assertThat(n.suspectsBefore()).hasSize(1);
        assertThat(n.suspectsBefore().get(0).groupIndex()).isEqualTo(1);
        assertThat(n.suspects()).isEmpty();
        assertThat(n.appliedCorrections()).hasSize(1);
        assertThat(n.ineffectiveCorrections()).isEmpty();
        var choruses = n.hymn().blocks().stream().filter(b -> b.type() == BlockType.CHORUS).toList();
        assertThat(choruses).hasSize(4);
        assertThat(choruses).allSatisfy(b -> assertThat(b.lines().get(0)).isEqualTo("coro zumbo Laria aqui"));
    }

    @Test
    void doisCorosCorrigirUmNaoMudaOOutro() {
        var source = hymn(602, "DOIS COROS", v(1, "estrofe um"), c("coro igual aqui"), v(2, "estrofe dois"),
                v(3, "estrofe tres"), c("coro igual aqui"), v(4, "estrofe quatro"));
        // os dois grupos de coro são diferentes na fonte só na posição; corrige o segundo (bloco 5)
        var n = (NormalizedHymn) HymnNormalizer.normalize(source, text(fix(602, 5, 1, "igual", "outro")));
        var choruses = n.hymn().blocks().stream().filter(b -> b.type() == BlockType.CHORUS).toList();
        assertThat(choruses.stream().map(b -> b.lines().get(0)).distinct())
                .containsExactlyInAnyOrder("coro igual aqui", "coro outro aqui");
        assertThat(choruses.get(0).lines().get(0)).isEqualTo("coro igual aqui");
        assertThat(choruses.get(choruses.size() - 1).lines().get(0)).isEqualTo("coro outro aqui");
    }

    @Test
    void posicaoUsaABlocoDaOrdemDaFonteMesmoComGrupoFundido() {
        var source = hymn(603, "FUSAO", v(1, "estrofe um"), c("coro parte um"), v(null, "continuacao do coro"),
                c("fim do coro"), v(2, "estrofe dois"));
        var n = (NormalizedHymn) HymnNormalizer.normalize(source, text(fix(603, 2, 3, "do", "de")));
        assertThat(n.appliedCorrections()).hasSize(1);
        assertThat(n.hymn().blocks().get(1).lines()).containsExactly("coro parte um", "continuacao do coro",
                "fim de coro");
    }

    @Test
    void correcaoSemEfeitoEInvalidaVaoParaIneficazesEOTextoFicaIgual() {
        var base = (NormalizedHymn) HymnNormalizer.normalize(like7());
        var corrections = new Corrections(
                List.of(new TitleCorrection(601, "Outro Titulo", "X", null, null)),
                List.of(fix(601, 9, 1, "a", "b"), fix(601, 1, 1, "estrofe um", "x")), List.of());
        var n = (NormalizedHymn) HymnNormalizer.normalize(like7(), corrections);
        assertThat(n.appliedCorrections()).isEmpty();
        assertThat(n.ineffectiveCorrections()).hasSize(3);
        assertThat(n.hymn()).isEqualTo(base.hymn());
    }

    @Test
    void tituloCorrigido() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(like7(),
                new Corrections(List.of(new TitleCorrection(601, "Titulo Ficticio", "Titulo Final", null, null)),
                        List.of(), List.of()));
        assertThat(n.hymn().title()).isEqualTo("Titulo Final");
        assertThat(n.originalTitle()).isEqualTo("TITULO FICTICIO");
        assertThat(n.appliedCorrections()).hasSize(1);
    }

    @Test
    void correcoesDeOutroHinoSaoIgnoradas() {
        var n = (NormalizedHymn) HymnNormalizer.normalize(like7(), text(fix(604, 1, 1, "estrofe", "x")));
        assertThat(n.appliedCorrections()).isEmpty();
        assertThat(n.ineffectiveCorrections()).isEmpty();
    }
}
