package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.Corrections.Accepted;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.review.spelling.SpellingChecker;
import com.adbelem43.harpa.importer.source.SourceGroup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Cruza os achados brutos (fonte sem correções) com o texto corrigido, os aceitos e as formas antigas:
 * brutos (antes) = corrigidos + aceitos + formas antigas + pendentes (depois), por categoria.
 */
public final class ReviewState {

    /** Uma linha da tabela por categoria. */
    public record Row(Category category, long raw, long corrected, long accepted, long oldForms, long pending) {
    }

    public record State(List<Row> rows, List<Finding> pending, List<Finding> accepted) {

        public long totalPending() {
            return pending.size();
        }
    }

    private ReviewState() {
    }

    /**
     * @param raw          hinos normalizados sem nenhuma correção
     * @param current      os mesmos hinos normalizados com as correções
     * @param corrections  o conteúdo de correcoes.json (para os aceitos)
     * @param bareSpelling verificador só com o dicionário (sem formas antigas); nulo = sem ortografia
     * @param fullSpelling verificador com dicionário e formas antigas; nulo = sem ortografia
     */
    public static State compute(List<NormalizedHymn> raw, List<NormalizedHymn> current, Corrections corrections,
                                SpellingChecker bareSpelling, SpellingChecker fullSpelling) {
        Map<Category, long[]> counts = new EnumMap<>(Category.class);
        for (Category c : Category.values()) {
            counts.put(c, new long[5]); // raw, corrected, accepted, oldForms, pending
        }

        Set<String> currentKeys = new HashSet<>();
        List<Finding> currentFindings = new ArrayList<>();
        for (NormalizedHymn n : current) {
            for (Finding f : FindingDetector.detect(n, fullSpelling)) {
                currentFindings.add(f);
                currentKeys.add(f.key());
            }
        }

        for (NormalizedHymn n : raw) {
            for (Finding f : FindingDetector.detect(n, fullSpelling)) {
                long[] row = counts.get(f.category());
                row[0]++;
                if (!currentKeys.contains(f.key())) {
                    row[1]++;
                }
            }
            if (bareSpelling != null && fullSpelling != null) {
                long forms = unknownCount(n, bareSpelling) - unknownCount(n, fullSpelling);
                counts.get(Category.ORTOGRAFIA)[0] += forms;
                counts.get(Category.ORTOGRAFIA)[3] += forms;
            }
        }

        List<Finding> pending = new ArrayList<>();
        List<Finding> accepted = new ArrayList<>();
        for (Finding f : currentFindings) {
            if (isAccepted(f, corrections.accepted())) {
                accepted.add(f);
                counts.get(f.category())[2]++;
            } else {
                pending.add(f);
                counts.get(f.category())[4]++;
            }
        }
        Comparator<Finding> order = Comparator.comparingInt(Finding::hymn).thenComparingInt(Finding::block)
                .thenComparingInt(Finding::line).thenComparingInt(Finding::start);
        pending.sort(order);
        accepted.sort(order);

        List<Row> rows = new ArrayList<>();
        counts.forEach((category, c) -> rows.add(new Row(category, c[0], c[1], c[2], c[3], c[4])));
        return new State(rows, pending, accepted);
    }

    private static boolean isAccepted(Finding f, List<Accepted> accepted) {
        for (Accepted a : accepted) {
            if (a.hymn() == f.hymn() && a.block() == f.block() && a.line() == f.line()
                    && a.category().equals(f.category().name())
                    && (a.excerpt().equals(f.excerpt()) || a.excerpt().equals(f.problem()))) {
                return true;
            }
        }
        return false;
    }

    private static long unknownCount(NormalizedHymn n, SpellingChecker checker) {
        long total = 0;
        for (SourceGroup g : n.groups()) {
            for (String line : g.lines()) {
                total += checker.unknownWords(line).size();
            }
        }
        return total;
    }

    /**
     * Escolhe o próximo lote entre os pendentes: filtra por categoria e confiança e fica com os {@code hymns}
     * primeiros hinos (em ordem de número).
     *
     * @param confidence {@code null} = a mais alta que ainda tem pendência; "todas" = sem filtro; ou
     *                   alta/media/baixa
     */
    public static List<Finding> selectLot(List<Finding> pending, int hymns, String confidence, Category category) {
        List<Finding> byCategory = pending.stream().filter(f -> category == null || f.category() == category)
                .toList();
        List<Finding> filtered;
        if ("todas".equalsIgnoreCase(confidence)) {
            filtered = byCategory;
        } else {
            Confidence wanted = Confidence.parse(confidence);
            if (wanted == null) {
                wanted = byCategory.stream().map(Finding::confidence).min(Comparator.naturalOrder()).orElse(null);
            }
            final Confidence chosen = wanted;
            filtered = byCategory.stream().filter(f -> f.confidence() == chosen).toList();
        }
        Set<Integer> allowed = new TreeSet<>();
        for (Finding f : filtered) {
            allowed.add(f.hymn());
            if (allowed.size() > hymns) {
                allowed.remove(f.hymn());
                break;
            }
        }
        return filtered.stream().filter(f -> allowed.contains(f.hymn())).toList();
    }
}
