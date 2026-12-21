package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.text.Excerpt;

import java.util.ArrayList;
import java.util.List;

/**
 * Sugestão só nas categorias seguras (decisão 2 do Gerente); nas demais devolve nulo ("revisar"). Função pura.
 * A sugestão é o novo texto do trecho mostrado ({@link Excerpt}); pode vir com correções extras em outras linhas
 * (pontuação levada para o fim da linha anterior).
 */
public final class SuggestionRules {

    /** Troca a {@code occurrence}-ésima ocorrência de {@code from} na linha {@code lineOffset} (0 = a do achado). */
    public record Edit(int lineOffset, String from, String to, int occurrence) {
    }

    /** {@code text} substitui o trecho do achado; {@code extra} são correções em outras linhas. */
    public record Suggestion(String text, List<Edit> extra) {
        public Suggestion {
            extra = List.copyOf(extra);
        }
    }

    private SuggestionRules() {
    }

    /**
     * @param blockLines as linhas do bloco do achado (na ordem da fonte)
     * @param lineIndex  posição (de 0) da linha do achado no bloco
     * @param excerpt    o trecho mostrado ao Gerente
     * @param ls         início do problema dentro do trecho
     * @param le         fim do problema dentro do trecho
     */
    public static Suggestion suggest(Category category, List<String> blockLines, int lineIndex, Excerpt excerpt,
                                     int ls, int le) {
        String t = excerpt.text();
        if (ls < 0 || le > t.length() || ls >= le) {
            return null;
        }
        return switch (category) {
            case LETRA_SOLTA -> looseLetter(t, le);
            case PONTUACAO_NO_INICIO -> leadingPunctuation(blockLines, lineIndex, t, le);
            case ASPAS_DESBALANCEADAS -> unbalancedQuote(blockLines, t, ls, le);
            case PALAVRA_COLADA -> gluedWord(t, ls);
            case CARACTERE_ESTRANHO -> strangeChar(t, ls, le);
            default -> null;
        };
    }

    /** {@code p ra} vira {@code p'ra} (forma dominante na fonte, DT-08). */
    private static Suggestion looseLetter(String t, int le) {
        if (le + 1 < t.length() && t.charAt(le) == ' ' && Character.isLetter(t.codePointAt(le + 1))) {
            return new Suggestion(t.substring(0, le) + "'" + t.substring(le + 1), List.of());
        }
        return null;
    }

    private static Suggestion leadingPunctuation(List<String> block, int lineIndex, String t, int le) {
        String rest = t.substring(le).stripLeading();
        if (rest.isEmpty() || lineIndex <= 0 || le != 1) {
            return null;
        }
        String punctuation = t.substring(0, le);
        String previous = block.get(lineIndex - 1);
        if (previous.isEmpty()) {
            return null;
        }
        if (String.valueOf(previous.charAt(previous.length() - 1)).matches("\\p{P}")) {
            return new Suggestion(rest, List.of());
        }
        Excerpt end = Excerpt.of(previous, previous.length(), previous.length());
        if (end.text().equals(previous)) {
            return null;
        }
        return new Suggestion(rest, List.of(new Edit(-1, end.text(), end.text() + punctuation, end.occurrence())));
    }

    private static Suggestion unbalancedQuote(List<String> block, String t, int ls, int le) {
        long quotes = block.stream().flatMapToInt(String::chars)
                .filter(c -> c == '"' || c == '\u201C' || c == '\u201D').count();
        if (quotes != 1) {
            return null;
        }
        return removal(t, ls, le);
    }

    private static Suggestion gluedWord(String t, int ls) {
        if (ls + 1 >= t.length()) {
            return null;
        }
        return new Suggestion(t.substring(0, ls + 1) + " " + t.substring(ls + 1), List.of());
    }

    private static Suggestion strangeChar(String t, int ls, int le) {
        if (t.charAt(ls) == '\uFFFD') {
            return null;
        }
        return removal(t, ls, le);
    }

    private static Suggestion removal(String t, int ls, int le) {
        String result = (t.substring(0, ls) + t.substring(le)).replaceAll(" {2,}", " ").strip();
        if (result.isEmpty() || result.equals(t)) {
            return null;
        }
        return new Suggestion(result, new ArrayList<>());
    }
}
