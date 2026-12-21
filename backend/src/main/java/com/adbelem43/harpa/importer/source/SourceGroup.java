package com.adbelem43.harpa.importer.source;

import java.util.List;

/** Um grupo de linhas da fonte; {@code label} é o número da estrofe (nulo para coro ou grupo sem número). */
public record SourceGroup(SourceGroupKind kind, Integer label, List<String> lines) {

    public SourceGroup {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    public SourceGroup withLines(List<String> newLines) {
        return new SourceGroup(kind, label, newLines);
    }
}
