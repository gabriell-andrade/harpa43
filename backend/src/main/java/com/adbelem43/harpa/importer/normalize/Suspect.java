package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroupKind;

/**
 * Linha suspeita; nada é corrigido automaticamente. {@code start} (inclusive) e {@code end} (exclusive) dizem onde
 * na linha está o problema; nas regras de bloco ou de linha toda, é a primeira palavra da linha.
 */
public record Suspect(int number, int groupIndex, SourceGroupKind kind, int lineIndex, SuspectRule rule,
                      String line, int start, int end) {
}
