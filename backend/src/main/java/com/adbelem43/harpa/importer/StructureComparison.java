package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Compara a estrutura dos hinos importados com a da fonte anterior (função pura, CA-06). */
public final class StructureComparison {

    public record Change(int number, Structure before, Structure after) {
    }

    private StructureComparison() {
    }

    public static List<Change> compare(Map<Integer, Structure> baseline, List<Hymn> hymns) {
        return hymns.stream()
                .filter(h -> baseline.containsKey(h.number()))
                .map(h -> new Change(h.number(), baseline.get(h.number()), of(h)))
                .filter(c -> !c.before().equals(c.after()))
                .sorted(Comparator.comparingInt(Change::number))
                .toList();
    }

    /** O coro vem repetido depois de cada estrofe, por isso só os distintos contam. */
    static Structure of(Hymn hymn) {
        long verses = hymn.blocks().stream().filter(b -> b.type() == BlockType.VERSE).count();
        long choruses = hymn.blocks().stream()
                .filter(b -> b.type() == BlockType.CHORUS)
                .map(HymnBlock::lines)
                .distinct()
                .count();
        return new Structure((int) verses, (int) choruses);
    }
}
