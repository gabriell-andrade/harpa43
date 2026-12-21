package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.model.Hymn;

import java.util.List;

/**
 * Hino pronto para gravar, com tudo que o relatório precisa.
 * Notas (tipo: detalhe): BR, TAG, ASPAS_SOLTAS (limpeza; o detalhe é a linha ou o pedaço original),
 * BLOCO_VAZIO (tipo e número do grupo), FUSAO_CORO (quantidade de linhas fundidas ao coro) e
 * AUTORIA_OWN_LINE/OWN_GROUP (detalhe = texto removido) e AUTORIA_GLUED ("linha antes => linha depois").
 * O relatório nunca imprime o detalhe cru de uma linha: usa trechos curtos.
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
