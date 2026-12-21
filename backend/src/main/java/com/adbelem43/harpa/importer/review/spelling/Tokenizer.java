package com.adbelem43.harpa.importer.review.spelling;

import java.util.ArrayList;
import java.util.List;

/**
 * Palavras de uma linha para a checagem ortográfica. Separam por espaço, pontuação e hífen (as partes de uma
 * ênclise ou mesóclise saem uma a uma); formas com apóstrofo entre letras ({@code p'ra}) ficam inteiras; qualquer
 * pedaço com algarismo é descartado (número não é palavra). Função pura.
 */
public final class Tokenizer {

    /** Uma palavra e sua posição na linha ({@code start} inclusive, {@code end} exclusive). */
    public record Token(String word, int start, int end) {
        public boolean startsWithUppercase() {
            return Character.isUpperCase(word.codePointAt(0));
        }
    }

    private Tokenizer() {
    }

    public static List<Token> tokenize(String line) {
        List<Token> out = new ArrayList<>();
        if (line == null) {
            return out;
        }
        int i = 0;
        int n = line.length();
        while (i < n) {
            if (!isWordChar(line, i)) {
                i++;
                continue;
            }
            int start = i;
            boolean digit = false;
            while (i < n) {
                int c = line.codePointAt(i);
                if (Character.isLetter(c)) {
                    i += Character.charCount(c);
                } else if (Character.isDigit(c)) {
                    digit = true;
                    i += Character.charCount(c);
                } else if (isApostrophe(c) && i > start && i + 1 < n && Character.isLetter(line.codePointAt(i + 1))
                        && Character.isLetter(line.codePointBefore(i))) {
                    i++;
                } else {
                    break;
                }
            }
            if (!digit) {
                out.add(new Token(line.substring(start, i), start, i));
            }
        }
        return out;
    }

    private static boolean isWordChar(String line, int i) {
        int c = line.codePointAt(i);
        return Character.isLetter(c) || Character.isDigit(c);
    }

    private static boolean isApostrophe(int c) {
        return c == '\'' || c == '\u2019';
    }
}
