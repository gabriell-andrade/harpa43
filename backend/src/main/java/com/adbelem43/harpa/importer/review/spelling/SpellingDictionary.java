package com.adbelem43.harpa.importer.review.spelling;

/** "A palavra existe?": a porta para qualquer dicionário ortográfico (hoje, Hunspell). */
public interface SpellingDictionary {

    /** Verdadeiro se o dicionário conhece a palavra exatamente como está. */
    boolean contains(String word);
}
