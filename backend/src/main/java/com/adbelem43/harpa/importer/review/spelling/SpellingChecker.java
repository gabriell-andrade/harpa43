package com.adbelem43.harpa.importer.review.spelling;

import com.adbelem43.harpa.importer.review.spelling.Tokenizer.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Palavras de uma linha que o dicionário não conhece, menos as formas antigas. Uma palavra é aceita se o dicionário a
 * conhece como está ou em minúsculas, ou se está em formas-antigas.txt. Palavras de uma letra permitidas
 * (a, e, o, à, é, ó) não são checadas; números nunca são palavras (o {@link Tokenizer} os descarta).
 */
public final class SpellingChecker {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final Set<String> ALLOWED_SINGLE_LETTERS = Set.of("a", "e", "o", "à", "é", "ó");

    private final SpellingDictionary dictionary;
    private final OldForms oldForms;

    public SpellingChecker(SpellingDictionary dictionary, OldForms oldForms) {
        this.dictionary = dictionary;
        this.oldForms = oldForms;
    }

    /** Palavras desconhecidas da linha, com posição, na ordem em que aparecem. */
    public List<Token> unknownWords(String line) {
        List<Token> out = new ArrayList<>();
        for (Token token : Tokenizer.tokenize(line)) {
            if (!isKnown(token.word())) {
                out.add(token);
            }
        }
        return out;
    }

    public boolean isKnown(String word) {
        String lower = word.toLowerCase(PT_BR);
        if (word.codePointCount(0, word.length()) == 1 && ALLOWED_SINGLE_LETTERS.contains(lower)) {
            return true;
        }
        String straight = word.replace('\u2019', '\'');
        return oldForms.contains(straight) || dictionary.contains(straight) || dictionary.contains(lower);
    }
}
