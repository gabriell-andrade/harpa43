package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceHymn;
import com.adbelem43.harpa.model.Hymn;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Orquestra as funções puras para um hino: limpeza, estrofe embutida, autoria, validação, suspeitos, expansão. */
public final class HymnNormalizer {

    private HymnNormalizer() {
    }

    public static NormalizationResult normalize(SourceHymn source) {
        List<Note> notes = new ArrayList<>();

        // 1. limpeza das linhas; blocos que ficam vazios são descartados
        List<SourceGroup> cleaned = new ArrayList<>();
        for (SourceGroup group : source.groups()) {
            LineCleaner.CleanedLines result = LineCleaner.clean(group.lines());
            notes.addAll(result.notes());
            if (result.lines().isEmpty()) {
                notes.add(new Note("BLOCO_VAZIO", group.kind() + " " + group.label()));
                continue;
            }
            cleaned.add(group.withLines(result.lines()));
        }

        // 2. estrofe que a fonte pôs dentro de outro bloco
        var recovery = EmbeddedVerseRecovery.recover(cleaned);
        recovery.recovered().forEach(n -> notes.add(new Note("ESTROFE_RECUPERADA", String.valueOf(n))));
        if (recovery.irregularNumbering()) {
            notes.add(new Note("FALHA_NUMERACAO", "estrofes fora da sequência 1..n"));
        }

        // 3. autoria
        var authorship = AuthorshipExtractor.extract(recovery.groups());
        String removedAuthor = authorship.author().orElse(null);
        if (authorship.kind() != AuthorshipKind.NONE) {
            notes.add(new Note("AUTORIA_" + authorship.kind(), removedAuthor));
        }
        List<SourceGroup> groups = authorship.groups();

        // 4. título: como vem na fonte (o leitor já tirou o número)
        String title = source.title() == null ? "" : source.title().strip();

        // 5. validação
        Optional<String> rejection = HymnValidator.validate(source.number(), title, groups,
                source.problems());
        if (rejection.isPresent()) {
            return new Rejection(source.number(), rejection.get());
        }

        // 6. suspeitos (antes da expansão) e 7. expansão
        List<Suspect> suspects = SuspectDetector.detect(source.number(), groups);
        Hymn hymn = new Hymn(source.number(), title, ChorusExpander.expand(groups));
        return new NormalizedHymn(hymn, authorship.kind(), removedAuthor, notes, suspects);
    }
}
