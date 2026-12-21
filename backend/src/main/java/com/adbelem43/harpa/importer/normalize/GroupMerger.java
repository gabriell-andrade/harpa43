package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;

import java.util.ArrayList;
import java.util.List;

/**
 * DT-06: grupo de estrofe sem número logo depois de um coro é continuação do coro.
 * A sequência {@code c, v(null), c[, v(null), c...]} vira um único coro. A nota {@code FUSAO_CORO} guarda só a
 * quantidade de linhas fundidas (nunca o texto da letra).
 */
public final class GroupMerger {

    public record MergeResult(List<SourceGroup> groups, List<Note> notes) {
    }

    private GroupMerger() {
    }

    public static MergeResult merge(List<SourceGroup> groups) {
        List<SourceGroup> out = new ArrayList<>();
        List<Note> notes = new ArrayList<>();
        boolean afterMerge = false;
        for (SourceGroup group : groups) {
            SourceGroup previous = out.isEmpty() ? null : out.get(out.size() - 1);
            boolean previousIsChorus = previous != null && previous.kind() == SourceGroupKind.CHORUS;
            boolean unnumberedVerse = group.kind() == SourceGroupKind.VERSE && group.label() == null;

            if (previousIsChorus && unnumberedVerse) {
                out.set(out.size() - 1, append(previous, group));
                notes.add(new Note("FUSAO_CORO", String.valueOf(group.lines().size())));
                afterMerge = true;
            } else if (previousIsChorus && afterMerge && group.kind() == SourceGroupKind.CHORUS) {
                out.set(out.size() - 1, append(previous, group));
                afterMerge = false;
            } else {
                out.add(group);
                afterMerge = false;
            }
        }
        return new MergeResult(List.copyOf(out), List.copyOf(notes));
    }

    private static SourceGroup append(SourceGroup base, SourceGroup extra) {
        List<String> lines = new ArrayList<>(base.lines());
        lines.addAll(extra.lines());
        return base.withLines(lines);
    }
}
