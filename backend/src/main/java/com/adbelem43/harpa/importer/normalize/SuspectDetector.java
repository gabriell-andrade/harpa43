package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detecta linhas suspeitas nos grupos (já limpos e ajustados, antes da expansão do coro). Cada achado informa
 * também onde na linha está o problema (início e fim).
 */
public final class SuspectDetector {

    public static final int MAX_BLOCK_LINES = 12;

    private static final Pattern QUOTE_CHAR = Pattern.compile("[\"\\u201C\\u201D]");
    private static final Pattern LONE_CONSONANT =
            Pattern.compile("(?:^|\\s)([b-df-hj-np-tv-zB-DF-HJ-NP-TV-Z])(?:\\s|$)");
    private static final Pattern LEADING_PUNCTUATION = Pattern.compile("^[,.;:!?)]");
    private static final Pattern BANG_IN_WORD = Pattern.compile("\\p{L}!\\p{L}");
    private static final Pattern GLUED_WORD = Pattern.compile("\\p{Ll}\\p{Lu}");
    private static final Pattern STRANGE_CHAR = Pattern.compile("[\\p{N}\\\\<>_*#|\\uFFFD]");

    private SuspectDetector() {
    }

    public static List<Suspect> detect(int number, List<SourceGroup> groups) {
        List<Suspect> out = new ArrayList<>();
        for (int g = 0; g < groups.size(); g++) {
            SourceGroup group = groups.get(g);
            List<String> lines = group.lines();
            if (group.kind() == SourceGroupKind.VERSE && group.label() == null && !lines.isEmpty()) {
                out.add(wholeLine(number, g, group.kind(), 0, SuspectRule.ESTROFE_SEM_NUMERO, lines.get(0)));
            }
            if (lines.size() > MAX_BLOCK_LINES) {
                out.add(wholeLine(number, g, group.kind(), 0, SuspectRule.BLOCO_LONGO, lines.get(0)));
            }
            checkQuotes(number, g, group, out);
            for (int l = 0; l < lines.size(); l++) {
                checkLine(number, g, group.kind(), l, lines.get(l), out);
            }
        }
        return out;
    }

    private static void checkLine(int number, int g, SourceGroupKind kind, int l, String line, List<Suspect> out) {
        addMatch(out, LONE_CONSONANT, 1, number, g, kind, l, SuspectRule.LETRA_SOLTA, line);
        addMatch(out, LEADING_PUNCTUATION, 0, number, g, kind, l, SuspectRule.PONTUACAO_NO_INICIO, line);
        addMatch(out, BANG_IN_WORD, 0, number, g, kind, l, SuspectRule.EXCLAMACAO_NA_PALAVRA, line);
        addMatch(out, GLUED_WORD, 0, number, g, kind, l, SuspectRule.PALAVRA_COLADA, line);
        addMatch(out, STRANGE_CHAR, 0, number, g, kind, l, SuspectRule.CARACTERE_ESTRANHO, line);
        if (AuthorshipExtractor.looksLikeAuthorship(line)) {
            out.add(wholeLine(number, g, kind, l, SuspectRule.POSSIVEL_AUTORIA, line));
        }
    }

    /** Primeira ocorrência do padrão; a posição é a do grupo de captura {@code group} (0 = o trecho todo). */
    private static void addMatch(List<Suspect> out, Pattern pattern, int group, int number, int g,
                                 SourceGroupKind kind, int l, SuspectRule rule, String line) {
        Matcher m = pattern.matcher(line);
        if (m.find()) {
            out.add(new Suspect(number, g, kind, l, rule, line, m.start(group), m.end(group)));
        }
    }

    /** Regras de bloco ou de linha toda: a posição é a primeira palavra da linha. */
    private static Suspect wholeLine(int number, int g, SourceGroupKind kind, int l, SuspectRule rule, String line) {
        int start = 0;
        while (start < line.length() && Character.isWhitespace(line.charAt(start))) {
            start++;
        }
        int end = start;
        while (end < line.length() && !Character.isWhitespace(line.charAt(end))) {
            end++;
        }
        return new Suspect(number, g, kind, l, rule, line, start, end);
    }

    private static void checkQuotes(int number, int g, SourceGroup group, List<Suspect> out) {
        long straight = 0;
        long opening = 0;
        long closing = 0;
        int firstQuoteLine = -1;
        List<String> lines = group.lines();
        for (int l = 0; l < lines.size(); l++) {
            String line = lines.get(l);
            long s = line.chars().filter(c -> c == '"').count();
            long o = line.chars().filter(c -> c == '\u201C').count();
            long c = line.chars().filter(ch -> ch == '\u201D').count();
            if ((s + o + c) > 0 && firstQuoteLine < 0) {
                firstQuoteLine = l;
            }
            straight += s;
            opening += o;
            closing += c;
        }
        if (straight % 2 != 0 || opening != closing) {
            String line = lines.get(firstQuoteLine);
            Matcher quote = QUOTE_CHAR.matcher(line);
            int at = quote.find() ? quote.start() : 0;
            out.add(new Suspect(number, g, group.kind(), firstQuoteLine, SuspectRule.ASPAS_DESBALANCEADAS, line,
                    at, Math.min(at + 1, line.length())));
        }
    }
}
