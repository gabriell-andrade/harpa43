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

    /**
     * Blocos da tela e, para cada um, o índice (de 0) do grupo de origem na lista de grupos recebida: um coro com
     * várias cópias na tela aponta sempre para o mesmo grupo.
     */
    public record Expanded(List<HymnBlock> blocks, List<Integer> origins) {
    }

    public static List<HymnBlock> expand(List<SourceGroup> groups) {
        return expandWithOrigin(groups).blocks();
    }

    public static Expanded expandWithOrigin(List<SourceGroup> groups) {
        List<HymnBlock> out = new ArrayList<>();
        List<Integer> origins = new ArrayList<>();
        HymnBlock currentChorus = null;
        int currentChorusOrigin = -1;
        for (int i = 0; i < groups.size(); i++) {
            SourceGroup group = groups.get(i);
            if (group.kind() == SourceGroupKind.CHORUS) {
                currentChorus = new HymnBlock(BlockType.CHORUS, group.lines());
                currentChorusOrigin = i;
                out.add(currentChorus);
                origins.add(i);
                continue;
            }
            out.add(new HymnBlock(BlockType.VERSE, group.lines()));
            origins.add(i);
            boolean nextIsChorus = i + 1 < groups.size() && groups.get(i + 1).kind() == SourceGroupKind.CHORUS;
            if (!nextIsChorus && currentChorus != null) {
                out.add(currentChorus);
                origins.add(currentChorusOrigin);
            }
        }
        return new Expanded(List.copyOf(out), List.copyOf(origins));
    }
}
