package com.adbelem43.harpa.importer.text;

import java.util.ArrayList;
import java.util.List;

/**
 * Trecho curto de uma linha, para todas as saídas (relatórios, listas, lotes, correções): nunca a linha inteira.
 *
 * <p>Parte das palavras tocadas pelo problema e acrescenta no máximo uma palavra de cada lado, até
 * {@value #MAX_WORDS} palavras e {@value #MAX_CHARS} caracteres. Se só coubesse a linha inteira, corta o contexto e
 * fica só a palavra do problema (uma palavra isolada não é verso). Função pura.
 *
 * @param text       o trecho
 * @param start      posição inicial do trecho na linha (inclusive)
 * @param end        posição final do trecho na linha (exclusive)
 * @param occurrence quantas vezes {@code text} aparece na linha até esta posição, contando esta (1 = primeira;
 *                   ocorrências sem sobreposição, da esquerda para a direita)
 */
public record Excerpt(String text, int start, int end, int occurrence) {

    public static final int MAX_WORDS = 3;
    public static final int MAX_CHARS = 40;

    /** Antes e depois de uma mudança, cada um como trecho curto. */
    public record Difference(Excerpt before, Excerpt after) {
    }

    private record Word(int start, int end) {
    }

    /** Trecho em volta do problema que ocupa {@code [start, end)} da linha. */
    public static Excerpt of(String line, int start, int end) {
        if (line == null || line.isBlank()) {
            return new Excerpt("", 0, 0, 1);
        }
        List<Word> words = words(line);
        int from = Math.max(0, Math.min(start, line.length()));
        int to = Math.max(from, Math.min(end, line.length()));

        int[] touched = touched(words, from, to);
        int first = touched[0];
        int last = touched[1];
        // o problema sozinho já não pode passar de 3 palavras e 40 caracteres
        while (last > first && (last - first + 1 > MAX_WORDS || length(words, first, last) > MAX_CHARS)) {
            last--;
        }
        // contexto: no máximo uma palavra de cada lado
        if (first > 0 && fits(words, first - 1, last)) {
            first--;
        }
        if (last < words.size() - 1 && fits(words, first, last + 1)) {
            last++;
        }
        // nunca a linha inteira (quando há mais de uma palavra)
        boolean whole = first == 0 && last == words.size() - 1 && words.size() > 1;
        if (whole) {
            first = touched[0];
            last = touched[1];
            while (last > first && first == 0 && last == words.size() - 1) {
                last--;
            }
        }
        int textStart = words.get(first).start();
        int textEnd = words.get(last).end();
        if (textEnd - textStart > MAX_CHARS) {
            textEnd = textStart + MAX_CHARS;
        }
        String text = line.substring(textStart, textEnd);
        return new Excerpt(text, textStart, textEnd, occurrenceOf(line, text, textStart));
    }

    /** Só o texto do trecho (atalho para {@link #of}). */
    public static String text(String line, int start, int end) {
        return of(line, start, end).text();
    }

    /**
     * Trechos do que mudou entre duas versões da mesma linha (prefixo e sufixo iguais são ignorados), ou nulo se as
     * linhas são iguais.
     */
    public static Difference difference(String before, String after) {
        if (before.equals(after)) {
            return null;
        }
        int max = Math.min(before.length(), after.length());
        int prefix = 0;
        while (prefix < max && before.charAt(prefix) == after.charAt(prefix)) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < max - prefix
                && before.charAt(before.length() - 1 - suffix) == after.charAt(after.length() - 1 - suffix)) {
            suffix++;
        }
        return new Difference(of(before, prefix, before.length() - suffix), of(after, prefix, after.length() - suffix));
    }

    private static int[] touched(List<Word> words, int from, int to) {
        int first = -1;
        int last = -1;
        if (from == to) {
            for (int i = 0; i < words.size(); i++) {
                Word w = words.get(i);
                if (w.start() <= from && from < w.end()) {
                    first = i;
                    last = i;
                    break;
                }
            }
            if (first < 0) {
                for (int i = words.size() - 1; i >= 0; i--) {
                    if (words.get(i).end() <= from) {
                        first = i;
                        last = i;
                        break;
                    }
                }
            }
            if (first < 0) {
                first = 0;
                last = 0;
            }
        } else {
            for (int i = 0; i < words.size(); i++) {
                Word w = words.get(i);
                if (w.end() > from && w.start() < to) {
                    if (first < 0) {
                        first = i;
                    }
                    last = i;
                }
            }
            if (first < 0) {
                // só espaço: as palavras dos dois lados dele
                for (int i = 0; i < words.size(); i++) {
                    if (words.get(i).end() <= from) {
                        first = i;
                    }
                    if (last < 0 && words.get(i).start() >= to) {
                        last = i;
                    }
                }
                if (first < 0) {
                    first = last < 0 ? 0 : last;
                }
                if (last < 0) {
                    last = first;
                }
            }
        }
        return new int[] {first, last};
    }

    private static boolean fits(List<Word> words, int first, int last) {
        return last - first + 1 <= MAX_WORDS && length(words, first, last) <= MAX_CHARS;
    }

    private static int length(List<Word> words, int first, int last) {
        return words.get(last).end() - words.get(first).start();
    }

    private static List<Word> words(String line) {
        List<Word> out = new ArrayList<>();
        int i = 0;
        while (i < line.length()) {
            while (i < line.length() && Character.isWhitespace(line.charAt(i))) {
                i++;
            }
            int begin = i;
            while (i < line.length() && !Character.isWhitespace(line.charAt(i))) {
                i++;
            }
            if (i > begin) {
                out.add(new Word(begin, i));
            }
        }
        return out;
    }

    /**
     * Posição da {@code n}-ésima ocorrência (de 1) de {@code text} na linha, contando sem sobreposição da esquerda
     * para a direita (a mesma conta de {@link Excerpt#occurrence()}), ou -1 se não existe.
     */
    public static int indexOfOccurrence(String line, String text, int n) {
        if (text == null || text.isEmpty() || n < 1) {
            return -1;
        }
        int index = line.indexOf(text);
        for (int count = 1; index >= 0; count++) {
            if (count == n) {
                return index;
            }
            index = line.indexOf(text, index + text.length());
        }
        return -1;
    }

    private static int occurrenceOf(String line, String text, int position) {
        int count = 0;
        int index = line.indexOf(text);
        while (index >= 0 && index <= position) {
            count++;
            if (index == position) {
                return count;
            }
            index = line.indexOf(text, index + Math.max(1, text.length()));
        }
        return Math.max(1, count);
    }
}
