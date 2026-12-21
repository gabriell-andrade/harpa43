package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.review.SuggestionRules.Suggestion;

import java.util.List;

/**
 * Um achado da revisão. A posição é (hino, bloco na ordem da fonte antes da expansão do coro, linha), ambos de 1; o
 * título duvidoso tem bloco 0 e linha 0. {@code problem} é só o pedaço problemático (chave interna, nunca impresso
 * além de uma palavra) e {@code excerpt} o trecho curto mostrado; {@code occurrence} é a ocorrência do trecho na
 * linha. {@code detail} é o título da fonte (só para título duvidoso). {@code suggestion} nulo = "revisar".
 */
public record Finding(int hymn, int block, int line, Category category, Confidence confidence, int start,
                      String problem, int ordinal, String excerpt, int occurrence, String detail,
                      Suggestion suggestion, List<Integer> screenBlocks, boolean chorus) {

    public Finding {
        screenBlocks = List.copyOf(screenBlocks);
    }

    public boolean isTitle() {
        return category == Category.TITULO_DUVIDOSO;
    }

    /** Identifica o achado entre execuções: posição, categoria, problema e ordem entre repetidos. */
    public String key() {
        return hymn + "|" + block + "|" + line + "|" + category + "|" + problem + "|" + ordinal;
    }
}
