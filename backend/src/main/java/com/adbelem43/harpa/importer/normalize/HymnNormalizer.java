package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.correction.CorrectionApplier;
import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceHymn;
import com.adbelem43.harpa.model.Hymn;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Orquestra as funções puras para um hino: limpeza, autoria, ajuste, título, validação, suspeitos antes, correções,
 * suspeitos depois, expansão.
 */
public final class HymnNormalizer {

    private HymnNormalizer() {
    }

    public static NormalizationResult normalize(SourceHymn source) {
        return normalize(source, Corrections.empty());
    }

    public static NormalizationResult normalize(SourceHymn source, Corrections corrections) {
        List<Note> notes = new ArrayList<>();

        // 1. limpeza das linhas; blocos que ficam vazios são descartados
        List<SourceGroup> cleaned = new ArrayList<>();
        for (SourceGroup group : source.groups()) {
            LineCleaner.CleanedLines result = LineCleaner.clean(group.lines());
            notes.addAll(result.notes());
            if (result.lines().isEmpty()) {
                notes.add(new Note("BLOCO_VAZIO", group.kind() + " " + group.label()));
                continue;
            }
            cleaned.add(group.withLines(result.lines()));
        }

        // 2. autoria
        var authorship = AuthorshipExtractor.extract(cleaned);
        String removedAuthor = authorship.author().orElse(null);
        if (authorship.kind() != AuthorshipKind.NONE) {
            String detail = removedAuthor;
            if (authorship.kind() == AuthorshipKind.GLUED) {
                detail = lastLine(cleaned) + " => " + lastLine(authorship.groups());
            }
            notes.add(new Note("AUTORIA_" + authorship.kind(), detail));
        }

        // 3. ajuste de grupos (coro com continuação sem número)
        var merged = GroupMerger.merge(authorship.groups());
        notes.addAll(merged.notes());
        List<SourceGroup> groups = merged.groups();

        // 4. título
        var title = TitleFormatter.format(source.title());

        // 5. validação
        Optional<String> rejection = HymnValidator.validate(source.number(), title.title(), groups,
                source.problems());
        if (rejection.isPresent()) {
            return new Rejection(source.number(), rejection.get());
        }

        // 6. suspeitos de antes das correções
        List<Suspect> suspectsBefore = SuspectDetector.detect(source.number(), groups);

        // 7. correções (DT-01): com o coro ainda como grupo único, valem para todas as cópias
        Corrections forHymn = corrections.forHymn(source.number());
        var textResult = CorrectionApplier.applyText(groups, forHymn.corrections());
        var titleResult = CorrectionApplier.applyTitle(title.title(), forHymn.titles());
        groups = textResult.groups();
        List<CorrectionOutcome> applied = new ArrayList<>();
        List<CorrectionOutcome> ineffective = new ArrayList<>();
        for (CorrectionOutcome outcome : concat(titleResult.outcomes(), textResult.outcomes())) {
            (outcome.applied() ? applied : ineffective).add(outcome);
        }

        // 8. suspeitos que restaram e 9. expansão
        List<Suspect> suspects = SuspectDetector.detect(source.number(), groups);
        Hymn hymn = new Hymn(source.number(), titleResult.title(), ChorusExpander.expand(groups));
        return new NormalizedHymn(hymn, source.title(), title.doubts(), authorship.kind(), removedAuthor,
                notes, suspects, suspectsBefore, applied, ineffective, groups);
    }

    private static List<CorrectionOutcome> concat(List<CorrectionOutcome> a, List<CorrectionOutcome> b) {
        List<CorrectionOutcome> out = new ArrayList<>(a);
        out.addAll(b);
        return out;
    }

    private static String lastLine(List<SourceGroup> groups) {
        List<String> lines = groups.get(groups.size() - 1).lines();
        return lines.get(lines.size() - 1);
    }
}
