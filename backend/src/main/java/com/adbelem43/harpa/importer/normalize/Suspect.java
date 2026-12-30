package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroupKind;

/** Posição de uma linha suspeita (sem o texto, DT-09); nada é corrigido automaticamente. */
public record Suspect(int number, int groupIndex, SourceGroupKind kind, int lineIndex, SuspectRule rule) {
}
