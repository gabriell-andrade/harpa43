package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
import com.adbelem43.harpa.importer.normalize.ChorusExpander;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.normalize.Suspect;
import com.adbelem43.harpa.importer.review.SuggestionRules.Suggestion;
import com.adbelem43.harpa.importer.review.spelling.SpellingChecker;
import com.adbelem43.harpa.importer.review.spelling.Tokenizer.Token;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import com.adbelem43.harpa.importer.text.Excerpt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Achados de um hino a partir dos suspeitos, do título duvidoso e da ortografia. A detecção roda nos grupos (antes da
 * expansão do coro), então um erro de coro gera um achado só, com os blocos da tela em {@code screenBlocks}.
 */
public final class FindingDetector {

    private FindingDetector() {
    }

    /** @param checker verificador de ortografia; nulo = sem a categoria ORTOGRAFIA */
    public static List<Finding> detect(NormalizedHymn n, SpellingChecker checker) {
        int number = n.hymn().number();
        List<SourceGroup> groups = n.groups();
        ChorusExpander.Expanded expanded = ChorusExpander.expandWithOrigin(groups);
        Map<String, Integer> ordinals = new HashMap<>();
        List<Finding> out = new ArrayList<>();

        boolean titleResolved = n.appliedCorrections().stream().anyMatch(CorrectionOutcome::isTitle);
        if (!n.titleDoubts().isEmpty() && !titleResolved) {
            String title = n.hymn().title();
            out.add(new Finding(number, 0, 0, Category.TITULO_DUVIDOSO, Confidence.ALTA, 0, title, 1, title, 1,
                    n.originalTitle(), new Suggestion(title, List.of()), List.of(), false));
        }

        for (Suspect s : n.suspects()) {
            Category category = Category.fromRule(s.rule());
            if (category == null) {
                continue;
            }
            out.add(make(number, groups, expanded, ordinals, s.groupIndex(), s.lineIndex(), category,
                    Confidence.ALTA, s.start(), s.end()));
        }

        if (checker != null) {
            for (int g = 0; g < groups.size(); g++) {
                List<String> lines = groups.get(g).lines();
                for (int l = 0; l < lines.size(); l++) {
                    for (Token token : checker.unknownWords(lines.get(l))) {
                        Confidence confidence = token.startsWithUppercase() && token.start() > 0
                                ? Confidence.BAIXA : Confidence.MEDIA;
                        out.add(make(number, groups, expanded, ordinals, g, l, Category.ORTOGRAFIA, confidence,
                                token.start(), token.end()));
                    }
                }
            }
        }
        out.sort(Comparator.comparingInt(Finding::block).thenComparingInt(Finding::line)
                .thenComparingInt(Finding::start).thenComparing(Finding::category));
        return out;
    }

    private static Finding make(int number, List<SourceGroup> groups, ChorusExpander.Expanded expanded,
                                Map<String, Integer> ordinals, int g, int l, Category category,
                                Confidence confidence, int start, int end) {
        SourceGroup group = groups.get(g);
        List<String> lines = group.lines();
        String line = lines.get(l);
        Excerpt excerpt = Excerpt.of(line, start, end);
        String problem = line.substring(start, end);
        int ordinal = ordinals.merge(g + "|" + l + "|" + category + "|" + problem, 1, Integer::sum);
        Suggestion suggestion = SuggestionRules.suggest(category, lines, l, excerpt, start - excerpt.start(),
                end - excerpt.start());
        List<Integer> screen = new ArrayList<>();
        for (int i = 0; i < expanded.origins().size(); i++) {
            if (expanded.origins().get(i) == g) {
                screen.add(i + 1);
            }
        }
        return new Finding(number, g + 1, l + 1, category, confidence, start, problem, ordinal, excerpt.text(),
                excerpt.occurrence(), null, suggestion, screen, group.kind() == SourceGroupKind.CHORUS);
    }
}
