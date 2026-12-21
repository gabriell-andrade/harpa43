package com.adbelem43.harpa.importer.normalize;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Limpeza de linhas da letra. Nunca altera maiúsculas/minúsculas nem corrige texto. */
public final class LineCleaner {

    public record CleanedLines(List<String> lines, List<Note> notes) {
    }

    private static final Pattern BR = Pattern.compile("(?i)<br\\s*/?>");
    private static final Pattern TAG = Pattern.compile("<[^>]*>");
    private static final Pattern CONTROL = Pattern.compile("[\\u0000-\\u001F\\u007F\\u00A0]");
    private static final Pattern SPACES = Pattern.compile(" {2,}");
    private static final Pattern TRAILING_QUOTES = Pattern.compile("\\s+[\"'\u201C\u201D\u2018\u2019]+$");

    private LineCleaner() {
    }

    public static CleanedLines clean(List<String> lines) {
        List<String> out = new ArrayList<>();
        List<Note> notes = new ArrayList<>();
        if (lines == null) {
            return new CleanedLines(out, notes);
        }
        for (String original : lines) {
            if (original == null) {
                continue;
            }
            String[] pieces = BR.split(original, -1);
            if (pieces.length > 1) {
                notes.add(new Note("BR", original));
            }
            for (String piece : pieces) {
                cleanPiece(piece, out, notes);
            }
        }
        return new CleanedLines(out, notes);
    }

    private static void cleanPiece(String piece, List<String> out, List<Note> notes) {
        String text = piece;
        if (TAG.matcher(text).find()) {
            notes.add(new Note("TAG", piece));
            text = TAG.matcher(text).replaceAll("");
        }
        text = text.replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&");
        text = CONTROL.matcher(text).replaceAll(" ");
        text = SPACES.matcher(text).replaceAll(" ").trim();
        var quotes = TRAILING_QUOTES.matcher(text);
        if (quotes.find()) {
            String cleaned = text.substring(0, quotes.start()).trim();
            notes.add(new Note("ASPAS_SOLTAS", text));
            text = cleaned;
        }
        if (!text.isEmpty()) {
            out.add(text);
        }
    }
}
