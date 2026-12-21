package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroupKind;

/** Linha suspeita para o relatório; nada é corrigido automaticamente. */
public record Suspect(int number, int groupIndex, SourceGroupKind kind, int lineIndex, SuspectRule rule,
                      String line) {
}
