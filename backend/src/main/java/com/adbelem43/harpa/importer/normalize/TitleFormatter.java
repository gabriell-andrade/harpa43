package com.adbelem43.harpa.importer.normalize;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Converte o título da fonte (tudo em maiúsculas) para o formato "Título Com Iniciais Maiúsculas". */
public final class TitleFormatter {

    public record FormattedTitle(String title, List<String> doubts) {
    }

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private static final Set<String> SMALL_WORDS = Set.of(
            "a", "as", "o", "os", "e", "ou", "de", "da", "das", "do", "dos", "em", "na", "nas", "no", "nos",
            "um", "uma", "uns", "umas", "ao", "aos", "à", "às", "por", "pela", "pelas", "pelo", "pelos",
            "com", "para", "pra", "sem", "sob");
    private static final Set<String> OBLIQUE_PRONOUNS = Set.of(
            "me", "te", "se", "nos", "vos", "lhe", "lhes", "o", "a", "os", "as", "lo", "la", "los", "las");
    private static final Set<String> ALLOWED_SINGLE_LETTERS = Set.of("a", "e", "o", "à", "é", "ó");
    private static final String OPENING_QUOTES = "\"'\u201C\u2018";
    private static final String CLOSING_QUOTES = "\"'\u201D\u2019";

    private TitleFormatter() {
    }

    public static FormattedTitle format(String raw) {
        if (raw == null || raw.isBlank()) {
            return new FormattedTitle("", List.of());
        }
        String normalized = raw.trim().replaceAll("\\s+", " ");
        String lower = normalized.toLowerCase(PT_BR);

        List<String> doubts = new ArrayList<>();
        collectDoubts(normalized, doubts);

        String[] tokens = lower.split(" ");
        StringBuilder out = new StringBuilder();
        boolean forceCapital = true;
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            int start = firstAlnum(token);
            int end = lastAlnum(token);
            if (i > 0) {
                out.append(' ');
            }
            if (start < 0) {
                out.append(token);
                continue;
            }
            String prefix = token.substring(0, start);
            String core = token.substring(start, end + 1);
            String suffix = token.substring(end + 1);
            boolean capital = forceCapital || containsAny(prefix, OPENING_QUOTES);
            out.append(prefix).append(formatCore(core, capital)).append(suffix);

            forceCapital = endsSentence(token);
            if (core.codePointCount(0, core.length()) == 1
                    && !ALLOWED_SINGLE_LETTERS.contains(core)
                    && Character.isLetter(core.codePointAt(0))) {
                doubts.add("palavra de uma letra: \"" + core.toUpperCase(PT_BR) + "\"");
            }
        }
        return new FormattedTitle(out.toString(), List.copyOf(doubts));
    }

    private static String formatCore(String core, boolean capital) {
        String[] parts = core.split("-", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append('-');
            }
            String part = parts[i];
            boolean cap;
            if (i == 0) {
                cap = capital || !SMALL_WORDS.contains(part);
            } else {
                cap = !OBLIQUE_PRONOUNS.contains(part);
            }
            sb.append(cap ? capitalizeWithApostrophe(part) : part);
        }
        return sb.toString();
    }

    private static String capitalizeWithApostrophe(String part) {
        int apostrophe = indexOfApostrophe(part);
        if (apostrophe < 0) {
            return capitalize(part);
        }
        return capitalize(part.substring(0, apostrophe)) + part.substring(apostrophe);
    }

    private static int indexOfApostrophe(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\'' || c == '\u2019') {
                return i;
            }
        }
        return -1;
    }

    private static String capitalize(String s) {
        if (s.isEmpty()) {
            return s;
        }
        int first = s.offsetByCodePoints(0, 1);
        return s.substring(0, first).toUpperCase(PT_BR) + s.substring(first);
    }

    private static boolean endsSentence(String token) {
        int end = token.length();
        while (end > 0 && CLOSING_QUOTES.indexOf(token.charAt(end - 1)) >= 0) {
            end--;
        }
        if (end == 0) {
            return false;
        }
        char c = token.charAt(end - 1);
        return c == ':' || c == '!' || c == '?' || c == '.';
    }

    private static void collectDoubts(String title, List<String> doubts) {
        if (title.indexOf('-') >= 0) {
            doubts.add("tem hífen");
        }
        if (indexOfApostrophe(title) >= 0) {
            doubts.add("tem apóstrofo");
        }
        if (containsAny(title, "\"\u201C\u201D\u2018")) {
            doubts.add("tem aspas");
        }
        if (title.chars().anyMatch(Character::isDigit)) {
            doubts.add("tem dígito");
        }
        if (title.indexOf(':') >= 0) {
            doubts.add("tem dois-pontos");
        }
        if (title.chars().anyMatch(Character::isLowerCase)) {
            doubts.add("tem letra minúscula na fonte");
        }
    }

    private static boolean containsAny(String text, String chars) {
        for (int i = 0; i < text.length(); i++) {
            if (chars.indexOf(text.charAt(i)) >= 0) {
                return true;
            }
        }
        return false;
    }

    private static int firstAlnum(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isLetterOrDigit(s.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private static int lastAlnum(String s) {
        for (int i = s.length() - 1; i >= 0; i--) {
            if (Character.isLetterOrDigit(s.charAt(i))) {
                return i;
            }
        }
        return -1;
    }
}
