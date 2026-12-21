package com.adbelem43.harpa.importer.correction;

import com.adbelem43.harpa.importer.correction.CorrectionOutcome.Status;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CorrectionApplierTests {

    private static final List<SourceGroup> GROUPS = List.of(
            new SourceGroup(SourceGroupKind.VERSE, 1, List.of("alfa beta gama", "zumboLaria delta ola ola ola")),
            new SourceGroup(SourceGroupKind.CHORUS, null, List.of("coro um", "coro dois")));

    private static TextCorrection fix(int block, int line, String from, String to, int occurrence) {
        return new TextCorrection(601, block, line, from, to, occurrence, null, null);
    }

    private static List<String> lines(CorrectionApplier.Result r, int group) {
        return r.groups().get(group).lines();
    }

    @Test
    void aplicaECuidaDaPosicao() {
        var r = CorrectionApplier.applyText(GROUPS, List.of(fix(1, 2, "zumboLaria", "zumbo Laria", 1)));
        assertThat(r.outcomes()).extracting(CorrectionOutcome::status).containsExactly(Status.APPLIED);
        assertThat(lines(r, 0)).containsExactly("alfa beta gama", "zumbo Laria delta ola ola ola");
        assertThat(lines(r, 1)).containsExactly("coro um", "coro dois");
    }

    @Test
    void naoMudaAQuantidadeDeLinhas() {
        var r = CorrectionApplier.applyText(GROUPS, List.of(fix(1, 1, "beta", "be ta", 1)));
        assertThat(lines(r, 0)).hasSize(2);
    }

    @Test
    void semEfeitoPorPosicaoInexistente() {
        var r = CorrectionApplier.applyText(GROUPS, List.of(
                fix(3, 1, "alfa", "x", 1), fix(1, 9, "alfa", "x", 1)));
        assertThat(r.outcomes()).extracting(CorrectionOutcome::status)
                .containsExactly(Status.NO_EFFECT, Status.NO_EFFECT);
        assertThat(r.groups()).isEqualTo(GROUPS);
        assertThat(r.outcomes().get(0).reason()).contains("bloco 3");
    }

    @Test
    void semEfeitoQuandoODeNaoAparece() {
        var r = CorrectionApplier.applyText(GROUPS, List.of(
                fix(1, 1, "inexistente", "x", 1), fix(1, 1, "alfa", "x", 2), fix(1, 1, "Alfa", "x", 1)));
        assertThat(r.outcomes()).extracting(CorrectionOutcome::status)
                .containsOnly(Status.NO_EFFECT);
        assertThat(r.groups()).isEqualTo(GROUPS);
    }

    @Test
    void ocorrenciaDois() {
        var r = CorrectionApplier.applyText(GROUPS, List.of(fix(1, 2, "ola", "ole", 2)));
        assertThat(lines(r, 0).get(1)).isEqualTo("zumboLaria delta ola ole ola");
    }

    @Test
    void duasCorrecoesNaMesmaLinhaEmOrdemCadaUmaSobreAAnterior() {
        var r = CorrectionApplier.applyText(GROUPS, List.of(
                fix(1, 1, "alfa", "omega", 1), fix(1, 1, "omega beta", "omega-beta", 1)));
        assertThat(r.outcomes()).extracting(CorrectionOutcome::status)
                .containsExactly(Status.APPLIED, Status.APPLIED);
        assertThat(lines(r, 0).get(0)).isEqualTo("omega-beta gama");
    }

    @Test
    void invalidaPorLinhaVaziaQuebraEDeIgualALinhaInteira() {
        var r = CorrectionApplier.applyText(GROUPS, List.of(
                fix(1, 1, "alfa beta gama", "outra", 1),
                fix(1, 1, "alfa", "a\nb", 1),
                fix(2, 1, "coro um", "   ", 1)));
        assertThat(r.outcomes()).extracting(CorrectionOutcome::status)
                .containsExactly(Status.INVALID, Status.INVALID, Status.INVALID);
        assertThat(r.groups()).isEqualTo(GROUPS);
        assertThat(r.outcomes().get(2).reason()).contains("inteira");
    }

    @Test
    void tituloAplicadoESemEfeito() {
        var ok = new TitleCorrection(601, "Titulo Hoje", "Titulo Final", null, null);
        var wrong = new TitleCorrection(601, "Outro", "Qualquer", null, null);
        var r = CorrectionApplier.applyTitle("Titulo Hoje", List.of(ok, wrong));
        assertThat(r.title()).isEqualTo("Titulo Final");
        assertThat(r.outcomes()).extracting(CorrectionOutcome::status)
                .containsExactly(Status.APPLIED, Status.NO_EFFECT);
        assertThat(r.outcomes().get(0).isTitle()).isTrue();
    }

    @Test
    void tituloVazioEhInvalido() {
        var r = CorrectionApplier.applyTitle("T", List.of(new TitleCorrection(601, "T", " ", null, null)));
        assertThat(r.title()).isEqualTo("T");
        assertThat(r.outcomes().get(0).status()).isEqualTo(Status.INVALID);
    }
}
