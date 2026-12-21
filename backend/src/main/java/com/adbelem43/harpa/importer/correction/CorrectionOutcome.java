package com.adbelem43.harpa.importer.correction;

import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;

/**
 * Resultado de aplicar uma correção. Só {@code APPLIED} muda o texto; os demais não são aplicados e saem nos
 * relatórios com o motivo. {@code AMBIGUOUS} está reservado para correções que não identificam um único lugar
 * (hoje a ocorrência sempre é explícita ou 1, então o aplicador não o produz).
 *
 * @param text  a correção de trecho (nula se for de título)
 * @param title a correção de título (nula se for de trecho)
 */
public record CorrectionOutcome(Status status, String reason, TextCorrection text, TitleCorrection title) {

    public enum Status { APPLIED, NO_EFFECT, AMBIGUOUS, INVALID }

    public static CorrectionOutcome of(Status status, String reason, TextCorrection correction) {
        return new CorrectionOutcome(status, reason, correction, null);
    }

    public static CorrectionOutcome of(Status status, String reason, TitleCorrection correction) {
        return new CorrectionOutcome(status, reason, null, correction);
    }

    public boolean applied() {
        return status == Status.APPLIED;
    }

    public boolean isTitle() {
        return title != null;
    }
}
