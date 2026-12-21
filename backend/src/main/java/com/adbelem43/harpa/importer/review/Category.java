package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.normalize.SuspectRule;

/** Categorias da lista de revisão. BLOCO_LONGO, ESTROFE_SEM_NUMERO e POSSIVEL_AUTORIA ficam de fora (estrutura). */
public enum Category {
    TITULO_DUVIDOSO,
    LETRA_SOLTA,
    PONTUACAO_NO_INICIO,
    ASPAS_DESBALANCEADAS,
    PALAVRA_COLADA,
    CARACTERE_ESTRANHO,
    EXCLAMACAO_NA_PALAVRA,
    ORTOGRAFIA;

    /** A categoria de uma regra de suspeito, ou nulo se a regra não entra na revisão. */
    public static Category fromRule(SuspectRule rule) {
        return switch (rule) {
            case LETRA_SOLTA -> LETRA_SOLTA;
            case PONTUACAO_NO_INICIO -> PONTUACAO_NO_INICIO;
            case ASPAS_DESBALANCEADAS -> ASPAS_DESBALANCEADAS;
            case PALAVRA_COLADA -> PALAVRA_COLADA;
            case CARACTERE_ESTRANHO -> CARACTERE_ESTRANHO;
            case EXCLAMACAO_NA_PALAVRA -> EXCLAMACAO_NA_PALAVRA;
            default -> null;
        };
    }
}
