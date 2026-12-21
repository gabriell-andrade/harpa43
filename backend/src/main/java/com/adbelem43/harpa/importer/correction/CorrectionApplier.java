package com.adbelem43.harpa.importer.correction;

import com.adbelem43.harpa.importer.correction.CorrectionOutcome.Status;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.text.Excerpt;

import java.util.ArrayList;
import java.util.List;

/**
 * Aplica as correções de UM hino nos grupos (já limpos e fundidos, antes da expansão do coro) e no título.
 * Função pura. A quantidade de linhas nunca muda (DT-06). Correção sem efeito ou inválida não é aplicada.
 */
public final class CorrectionApplier {

    public record Result(List<SourceGroup> groups, List<CorrectionOutcome> outcomes) {
    }

    public record TitleResult(String title, List<CorrectionOutcome> outcomes) {
    }

    private CorrectionApplier() {
    }

    /** Correções de trecho, na ordem do arquivo, cada uma sobre o resultado da anterior. */
    public static Result applyText(List<SourceGroup> groups, List<TextCorrection> corrections) {
        List<List<String>> lines = new ArrayList<>();
        for (SourceGroup g : groups) {
            lines.add(new ArrayList<>(g.lines()));
        }
        List<CorrectionOutcome> outcomes = new ArrayList<>();
        for (TextCorrection c : corrections) {
            outcomes.add(applyOne(lines, c));
        }
        List<SourceGroup> out = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            out.add(groups.get(i).withLines(lines.get(i)));
        }
        return new Result(List.copyOf(out), List.copyOf(outcomes));
    }

    private static CorrectionOutcome applyOne(List<List<String>> lines, TextCorrection c) {
        if (c.block() < 1 || c.block() > lines.size()) {
            return CorrectionOutcome.of(Status.NO_EFFECT, "bloco " + c.block() + " não existe", c);
        }
        List<String> block = lines.get(c.block() - 1);
        if (c.line() < 1 || c.line() > block.size()) {
            return CorrectionOutcome.of(Status.NO_EFFECT, "linha " + c.line() + " não existe no bloco " + c.block(),
                    c);
        }
        String line = block.get(c.line() - 1);
        int index = Excerpt.indexOfOccurrence(line, c.from(), c.occurrence());
        if (index < 0) {
            return CorrectionOutcome.of(Status.NO_EFFECT,
                    "o trecho a trocar não aparece (ocorrência " + c.occurrence() + ") na linha", c);
        }
        if (c.to().contains("\n") || c.to().contains("\r")) {
            return CorrectionOutcome.of(Status.INVALID, "a correção traz quebra de linha", c);
        }
        if (c.from().equals(line)) {
            return CorrectionOutcome.of(Status.INVALID, "o trecho a trocar é a linha inteira", c);
        }
        String result = line.substring(0, index) + c.to() + line.substring(index + c.from().length());
        if (result.isBlank()) {
            return CorrectionOutcome.of(Status.INVALID, "a linha ficaria vazia", c);
        }
        block.set(c.line() - 1, result);
        return CorrectionOutcome.of(Status.APPLIED, "aplicada", c);
    }

    /** Correções de título; {@code from} precisa bater com o título atual. */
    public static TitleResult applyTitle(String title, List<TitleCorrection> corrections) {
        String current = title;
        List<CorrectionOutcome> outcomes = new ArrayList<>();
        for (TitleCorrection c : corrections) {
            if (!c.from().equals(current)) {
                outcomes.add(CorrectionOutcome.of(Status.NO_EFFECT, "o título atual não é o esperado", c));
            } else if (c.to().isBlank() || c.to().contains("\n") || c.to().contains("\r")) {
                outcomes.add(CorrectionOutcome.of(Status.INVALID, "título final vazio ou com quebra de linha", c));
            } else {
                current = c.to();
                outcomes.add(CorrectionOutcome.of(Status.APPLIED, "aplicada", c));
            }
        }
        return new TitleResult(current, List.copyOf(outcomes));
    }
}
