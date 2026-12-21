package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;

import java.util.List;
import java.util.Optional;

public final class HymnValidator {

    public static final int MIN_NUMBER = 1;
    public static final int MAX_NUMBER = 640;

    private HymnValidator() {
    }

    /** Devolve o motivo (em português) para ignorar o hino, ou vazio se ele é válido. */
    public static Optional<String> validate(Integer number, String title, List<SourceGroup> groups,
                                            List<String> readProblems) {
        if (readProblems != null && !readProblems.isEmpty()) {
            return Optional.of("problema de leitura: " + String.join("; ", readProblems));
        }
        if (number == null || number < MIN_NUMBER || number > MAX_NUMBER) {
            return Optional.of("número inválido: " + number);
        }
        if (title == null || title.isBlank()) {
            return Optional.of("sem título");
        }
        boolean hasVerse = groups != null && groups.stream()
                .anyMatch(g -> g.kind() == SourceGroupKind.VERSE && !g.lines().isEmpty());
        if (!hasVerse) {
            return Optional.of("sem nenhuma estrofe");
        }
        return Optional.empty();
    }
}
