package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * DT-04: recupera a estrofe que a fonte pôs dentro de outro bloco. Quando falta a estrofe N e exatamente uma
 * linha de outro bloco começa com "N ", essa linha e as seguintes daquele bloco viram a estrofe N, sem o número.
 * A linha não pode ser a primeira do bloco (o bloco de origem sumiria). Só separa; não corrige palavras.
 */
public final class EmbeddedVerseRecovery {

    /** @param irregularNumbering as estrofes, mesmo depois da recuperação, não formam 1..n */
    public record Recovery(List<SourceGroup> groups, List<Integer> recovered, boolean irregularNumbering) {
    }

    private record Position(int group, int line) {
    }

    private EmbeddedVerseRecovery() {
    }

    public static Recovery recover(List<SourceGroup> groups) {
        List<SourceGroup> result = new ArrayList<>(groups);
        List<Integer> recovered = new ArrayList<>();
        int highest = labels(result).stream().mapToInt(Integer::intValue).max().orElse(0);
        for (int n = 1; n < highest; n++) {
            if (labels(result).contains(n)) {
                continue;
            }
            List<Position> found = linesStartingWith(result, n + " ");
            if (found.size() == 1 && found.get(0).line() > 0) {
                split(result, found.get(0), n);
                recovered.add(n);
            }
        }
        return new Recovery(List.copyOf(result), List.copyOf(recovered), isIrregular(labels(result)));
    }

    private static List<Integer> labels(List<SourceGroup> groups) {
        return groups.stream()
                .filter(g -> g.kind() == SourceGroupKind.VERSE)
                .map(SourceGroup::label)
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<Position> linesStartingWith(List<SourceGroup> groups, String prefix) {
        List<Position> found = new ArrayList<>();
        for (int g = 0; g < groups.size(); g++) {
            List<String> lines = groups.get(g).lines();
            for (int l = 0; l < lines.size(); l++) {
                if (lines.get(l).startsWith(prefix)) {
                    found.add(new Position(g, l));
                }
            }
        }
        return found;
    }

    private static void split(List<SourceGroup> groups, Position at, int number) {
        SourceGroup source = groups.get(at.group());
        List<String> moved = new ArrayList<>(source.lines().subList(at.line(), source.lines().size()));
        moved.set(0, moved.get(0).substring(String.valueOf(number).length()).strip());
        groups.set(at.group(), source.withLines(source.lines().subList(0, at.line())));

        int index = 0;
        while (index < groups.size() && !isLaterVerse(groups.get(index), number)) {
            index++;
        }
        groups.add(index, new SourceGroup(SourceGroupKind.VERSE, number, moved));
    }

    private static boolean isLaterVerse(SourceGroup group, int number) {
        return group.kind() == SourceGroupKind.VERSE && group.label() != null && group.label() > number;
    }

    private static boolean isIrregular(List<Integer> labels) {
        for (int i = 0; i < labels.size(); i++) {
            if (labels.get(i) != i + 1) {
                return true;
            }
        }
        return false;
    }
}
