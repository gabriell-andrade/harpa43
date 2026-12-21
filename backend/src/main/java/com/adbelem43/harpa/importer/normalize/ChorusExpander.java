package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.HymnBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * DT-07: depois de cada estrofe entra o coro vigente, a menos que o próximo grupo já seja um coro
 * (ele será emitido na vez dele). O coro vigente é o último coro emitido.
 */
public final class ChorusExpander {

    private ChorusExpander() {
    }

    public static List<HymnBlock> expand(List<SourceGroup> groups) {
        List<HymnBlock> out = new ArrayList<>();
        HymnBlock currentChorus = null;
        for (int i = 0; i < groups.size(); i++) {
            SourceGroup group = groups.get(i);
            if (group.kind() == SourceGroupKind.CHORUS) {
                currentChorus = new HymnBlock(BlockType.CHORUS, group.lines());
                out.add(currentChorus);
                continue;
            }
            out.add(new HymnBlock(BlockType.VERSE, group.lines()));
            boolean nextIsChorus = i + 1 < groups.size() && groups.get(i + 1).kind() == SourceGroupKind.CHORUS;
            if (!nextIsChorus && currentChorus != null) {
                out.add(currentChorus);
            }
        }
        return List.copyOf(out);
    }
}
