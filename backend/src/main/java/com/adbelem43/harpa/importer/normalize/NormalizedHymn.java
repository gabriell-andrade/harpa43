package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.model.Hymn;

import java.util.List;

/**
 * Hino pronto para gravar, com tudo que o relatório precisa.
 * Notas (tipo: detalhe): BR, TAG, ASPAS_SOLTAS (limpeza; o detalhe é a linha ou o pedaço original),
 * BLOCO_VAZIO (tipo e número do grupo), FUSAO_CORO (quantidade de linhas fundidas ao coro) e
 * AUTORIA_OWN_LINE/OWN_GROUP (detalhe = texto removido) e AUTORIA_GLUED ("linha antes => linha depois").
 * {@code groups} são os grupos finais (depois das correções, antes da expansão do coro): a posição "bloco" das
 * correções e dos achados é o índice deles mais 1. {@code suspects} são os suspeitos depois das correções (o que ficou) e {@code suspectsBefore} os de antes delas;
 * {@code appliedCorrections} são as aplicadas e {@code ineffectiveCorrections} as sem efeito, ambíguas ou
 * inválidas (com o motivo). O relatório nunca imprime o detalhe cru de uma linha: usa trechos curtos.
 */
public record NormalizedHymn(Hymn hymn, String originalTitle, List<String> titleDoubts,
                             AuthorshipKind authorshipKind, String author,
                             List<Note> notes, List<Suspect> suspects, List<Suspect> suspectsBefore,
                             List<CorrectionOutcome> appliedCorrections,
                             List<CorrectionOutcome> ineffectiveCorrections,
                             List<SourceGroup> groups) implements NormalizationResult {

    public NormalizedHymn {
        groups = List.copyOf(groups);
        titleDoubts = List.copyOf(titleDoubts);
        notes = List.copyOf(notes);
        suspects = List.copyOf(suspects);
        suspectsBefore = List.copyOf(suspectsBefore);
        appliedCorrections = List.copyOf(appliedCorrections);
        ineffectiveCorrections = List.copyOf(ineffectiveCorrections);
    }
}
