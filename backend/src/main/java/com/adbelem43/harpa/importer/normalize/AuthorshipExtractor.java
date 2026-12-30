package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Remove a autoria (iniciais do autor) do fim do hino. Só olha a última linha do último grupo
 * (e a anterior, no caso "E.J. e" + "F.S."), e iniciais coladas no fim da penúltima (DT-05). Linhas com cara de autoria fora do fim não são tocadas.
 */
public final class AuthorshipExtractor {

    public enum AuthorshipKind { NONE, OWN_LINE, GLUED, OWN_GROUP }

    public record AuthorshipResult(List<SourceGroup> groups, Optional<String> author, AuthorshipKind kind) {
    }

    private static final String INITIAL = "\\p{Lu}\\p{Ll}{0,2}\\.";
    private static final String INITIALS_GROUP = "(?:" + INITIAL + ")+(?:\\p{Lu}\\p{Ll}{0,2})?";
    private static final String SEP = "\\s*(?:/|,|&|\\be\\b)?\\s*";
    private static final String AUTHOR_CORE = INITIALS_GROUP + "(?:" + SEP + INITIALS_GROUP + ")*";

    private static final Pattern AUTHOR_LINE = Pattern.compile("^" + AUTHOR_CORE + "[\\s.,;]*$");
    private static final Pattern AUTHOR_OPEN = Pattern.compile("^" + AUTHOR_CORE + "\\s*(?:/|,|&|\\be)\\s*$");
    private static final Pattern GLUED = Pattern.compile("^(.*[.!?,;])\\s+(" + AUTHOR_CORE + "[\\s.,;]*)$");
    private static final Pattern AUTOR_LABEL = Pattern.compile("^Autor(?:es)?\\s*:.*$");
    private static final Pattern DOTTED_INITIAL = Pattern.compile(INITIAL);

    private AuthorshipExtractor() {
    }

    public static AuthorshipResult extract(List<SourceGroup> groups) {
        if (groups == null || groups.isEmpty()) {
            return new AuthorshipResult(groups == null ? List.of() : groups, Optional.empty(), AuthorshipKind.NONE);
        }
        int lastIndex = groups.size() - 1;
        SourceGroup last = groups.get(lastIndex);
        List<String> lines = new ArrayList<>(last.lines());
        if (lines.isEmpty()) {
            return new AuthorshipResult(groups, Optional.empty(), AuthorshipKind.NONE);
        }

        String lastLine = lines.get(lines.size() - 1);
        if (isAuthorLine(lastLine)) {
            List<String> removed = new ArrayList<>();
            removed.add(lines.remove(lines.size() - 1));
            if (!lines.isEmpty() && AUTHOR_OPEN.matcher(lines.get(lines.size() - 1)).matches()
                    && hasDottedInitial(lines.get(lines.size() - 1))) {
                removed.add(0, lines.remove(lines.size() - 1));
            }
            String author = String.join(" ", removed);
            return build(groups, lastIndex, lines, author,
                    lines.isEmpty() ? AuthorshipKind.OWN_GROUP : AuthorshipKind.OWN_LINE);
        }

        Matcher glued = GLUED.matcher(lastLine);
        if (glued.matches() && isRealInitials(glued.group(2))) {
            lines.set(lines.size() - 1, glued.group(1).trim());
            return build(groups, lastIndex, lines, glued.group(2).trim(), AuthorshipKind.GLUED);
        }

        // DT-05: iniciais coladas na penúltima linha; pede duas iniciais ou mais, para não cortar letra
        int penultimate = lines.size() - 2;
        if (penultimate >= 0) {
            Matcher earlier = GLUED.matcher(lines.get(penultimate));
            if (earlier.matches() && countDottedInitials(earlier.group(2)) >= 2 && isRealInitials(earlier.group(2))) {
                lines.set(penultimate, earlier.group(1).trim());
                return build(groups, lastIndex, lines, earlier.group(2).trim(), AuthorshipKind.GLUED);
            }
        }

        return new AuthorshipResult(groups, Optional.empty(), AuthorshipKind.NONE);
    }

    private static AuthorshipResult build(List<SourceGroup> groups, int lastIndex, List<String> newLines,
                                          String author, AuthorshipKind kind) {
        List<SourceGroup> result = new ArrayList<>(groups.subList(0, lastIndex));
        if (!newLines.isEmpty()) {
            result.add(groups.get(lastIndex).withLines(newLines));
        }
        return new AuthorshipResult(List.copyOf(result), Optional.of(author), kind);
    }

    /** Linha inteira com cara de autoria (usado para sinalizar autoria fora do fim do hino). */
    public static boolean looksLikeAuthorship(String line) {
        return line != null && isAuthorLine(line);
    }

    private static boolean isAuthorLine(String line) {
        String trimmed = line.trim();
        if (AUTOR_LABEL.matcher(trimmed).matches()) {
            return true;
        }
        return AUTHOR_LINE.matcher(trimmed).matches() && isRealInitials(trimmed);
    }

    private static boolean hasDottedInitial(String text) {
        return DOTTED_INITIAL.matcher(text).find();
    }

    private static int countDottedInitials(String text) {
        Matcher m = DOTTED_INITIAL.matcher(text);
        int count = 0;
        while (m.find()) {
            count++;
        }
        return count;
    }

    /**
     * Descarta palavras comuns que parecem iniciais: "Ó.", "Oh.", e uma única "inicial" com minúsculas
     * ("Sim.", "Paz."). Iniciais de verdade têm 2 ou mais letras maiúsculas com ponto, ou uma só letra.
     */
    private static boolean isRealInitials(String text) {
        String t = text.trim().replaceAll("[\\s.,;]+$", "");
        if (t.equalsIgnoreCase("Ó") || t.equalsIgnoreCase("Oh")) {
            return false;
        }
        int count = countDottedInitials(text);
        if (count == 0) {
            return false;
        }
        boolean hasLowercase = text.chars().anyMatch(Character::isLowerCase);
        boolean hasSeparator = text.matches(".*[/,&].*") || text.matches(".*\\se\\s.*");
        if (count == 1 && hasLowercase && !hasSeparator && t.length() > 1 && !t.matches("\\p{Lu}")) {
            // Uma palavra só como "Sim." ou "Fr." sozinha: ambígua; só vale se for uma letra.
            return false;
        }
        return true;
    }
}
