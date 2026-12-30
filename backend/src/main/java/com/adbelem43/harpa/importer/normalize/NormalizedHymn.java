package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.model.Hymn;

import java.util.List;

/**
 * Hino pronto para gravar, com tudo que o relatório precisa.
 * Notas: BR, TAG, ASPAS_SOLTAS (limpeza), BLOCO_VAZIO, FUSAO_CORO, AUTORIA_OWN_LINE/GLUED/OWN_GROUP (detail = texto removido;
 * AUTORIA_GLUED traz "linha antes => linha depois") e TITULO.
 */
public record NormalizedHymn(Hymn hymn, String originalTitle, List<String> titleDoubts,
                             AuthorshipKind authorshipKind, String author,
                             List<Note> notes, List<Suspect> suspects) implements NormalizationResult {

    public NormalizedHymn {
        titleDoubts = List.copyOf(titleDoubts);
        notes = List.copyOf(notes);
        suspects = List.copyOf(suspects);
    }
}
