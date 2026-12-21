package com.adbelem43.harpa.importer.review;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê o lote preenchido pelo Gerente (ida e volta com {@link LotWriter}). Cabeçalho ilegível vira erro. */
public final class LotParser {

    /**
     * Um achado do lote com a decisão. {@code block} e {@code line} são 0 no título duvidoso;
     * {@code excerpt} é o trecho (no título, o título formatado); {@code suggestion} nulo = "revisar".
     */
    public record Entry(String id, int hymn, int block, int line, Category category, Confidence confidence,
                        String excerpt, String suggestion, String decision, String correction, int fileLine) {
    }

    public record ParsedLot(String batchId, List<Entry> entries, List<String> errors) {
    }

    private static final Pattern BATCH = Pattern.compile("^#\\s+Lote de revisão\\s+(\\S+)\\s*$");
    private static final Pattern HEADER = Pattern.compile("^###\\s+(A-\\d+)\\s+·\\s+hino\\s+(\\d+)\\s+·\\s+"
            + "(?:título|bloco\\s+(\\d+)(?:\\s*\\([^)]*\\))?\\s+·\\s+linha\\s+(\\d+))\\s+·\\s+([A-Z_]+)\\s+·\\s+"
            + "(\\S+)\\s*$");
    private static final Pattern FIELD = Pattern.compile(
            "^-\\s*(trecho|sugestão|título da fonte|título formatado|decisão|correção)\\s*:\\s?(.*)$");

    private LotParser() {
    }

    public static ParsedLot parse(String markdown) {
        List<Entry> entries = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        String batchId = null;
        Builder current = null;
        int number = 0;
        for (String raw : markdown.split("\\R", -1)) {
            number++;
            String line = raw.stripTrailing();
            Matcher batch = BATCH.matcher(line);
            if (batchId == null && batch.matches()) {
                batchId = batch.group(1);
                continue;
            }
            if (line.startsWith("###")) {
                finish(current, entries, errors);
                current = null;
                Matcher h = HEADER.matcher(line);
                if (!h.matches()) {
                    errors.add("linha " + number + ": cabeçalho de achado ilegível");
                    continue;
                }
                Category category = parseCategory(h.group(5));
                Confidence confidence = Confidence.parse(h.group(6));
                if (category == null || confidence == null) {
                    errors.add("linha " + number + ": categoria ou confiança desconhecida em " + h.group(1));
                    continue;
                }
                current = new Builder(h.group(1), Integer.parseInt(h.group(2)),
                        h.group(3) == null ? 0 : Integer.parseInt(h.group(3)),
                        h.group(4) == null ? 0 : Integer.parseInt(h.group(4)), category, confidence, number);
                continue;
            }
            if (current != null) {
                Matcher f = FIELD.matcher(line);
                if (f.matches()) {
                    current.set(f.group(1), f.group(2));
                }
            }
        }
        finish(current, entries, errors);
        return new ParsedLot(batchId, entries, errors);
    }

    private static void finish(Builder b, List<Entry> entries, List<String> errors) {
        if (b == null) {
            return;
        }
        if (b.excerpt == null) {
            errors.add(b.id + ": falta o trecho");
            return;
        }
        entries.add(new Entry(b.id, b.hymn, b.block, b.line, b.category, b.confidence, b.excerpt, b.suggestion,
                b.decision, b.correction, b.fileLine));
    }

    private static Category parseCategory(String text) {
        try {
            return Category.valueOf(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Tira os « » de uma ponta a outra, se houver. */
    static String unwrap(String value) {
        String v = value.strip();
        if (v.length() >= 2 && v.startsWith("«") && v.endsWith("»")) {
            return v.substring(1, v.length() - 1);
        }
        return v;
    }

    private static final class Builder {
        final String id;
        final int hymn;
        final int block;
        final int line;
        final Category category;
        final Confidence confidence;
        final int fileLine;
        String excerpt;
        String suggestion;
        String decision = "";
        String correction = "";

        Builder(String id, int hymn, int block, int line, Category category, Confidence confidence, int fileLine) {
            this.id = id;
            this.hymn = hymn;
            this.block = block;
            this.line = line;
            this.category = category;
            this.confidence = confidence;
            this.fileLine = fileLine;
        }

        void set(String field, String value) {
            switch (field) {
                case "trecho", "título formatado" -> excerpt = unwrap(value);
                case "sugestão" -> suggestion = value.strip().equals("revisar") ? null : unwrap(value);
                case "decisão" -> decision = value.strip();
                case "correção" -> correction = unwrap(value);
                default -> { }
            }
        }
    }
}
