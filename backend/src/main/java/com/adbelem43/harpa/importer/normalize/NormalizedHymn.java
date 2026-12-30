package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.model.Hymn;

import java.util.List;

/**
 * Hino pronto para gravar, com tudo que o relatório precisa.
 * Notas: BR, TAG, ASPAS_SOLTAS (limpeza), BLOCO_VAZIO, ESTROFE_RECUPERADA (detail = número), FALHA_NUMERACAO e
 * AUTORIA_OWN_LINE/GLUED/OWN_GROUP (detail = texto removido).
 */
public record NormalizedHymn(Hymn hymn, AuthorshipKind authorshipKind, String author,
                             List<Note> notes, List<Suspect> suspects) implements NormalizationResult {

    public NormalizedHymn {
        notes = List.copyOf(notes);
        suspects = List.copyOf(suspects);
    }
}
