package com.adbelem43.harpa.importer.review.spelling;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Formas antigas aceitas em todos os hinos ({@code data/formas-antigas.txt}): uma palavra por linha, sem diferenciar
 * maiúsculas (pt-BR) e com acentos; {@code #} inicia comentário (linha inteira ou no fim da linha); linhas vazias
 * são ignoradas. A leitura é só de palavras; nenhum verso entra aqui.
 */
public final class OldForms {

    /** Cabeçalho da seção onde a revisão acrescenta as palavras decididas. */
    public static final String ADDED_SECTION = "# acrescentadas na revisão";

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final Set<String> words;

    public OldForms(Collection<String> words) {
        Set<String> set = new TreeSet<>();
        words.forEach(w -> set.add(normalize(w)));
        this.words = Set.copyOf(set);
    }

    public static OldForms empty() {
        return new OldForms(List.of());
    }

    /** Lê o arquivo; sem arquivo, não há formas antigas. */
    public static OldForms readIfExists(Path file) throws IOException {
        if (file == null || !Files.isRegularFile(file)) {
            return empty();
        }
        return new OldForms(parse(Files.readAllLines(file, StandardCharsets.UTF_8)));
    }

    public boolean contains(String word) {
        return words.contains(normalize(word));
    }

    public int size() {
        return words.size();
    }

    /**
     * Acrescenta palavras na seção {@link #ADDED_SECTION} (criada no fim se não existir), em ordem alfabética, sem
     * repetir nenhuma palavra já presente no arquivo e sem mexer nas linhas existentes fora da seção.
     */
    public static void addToFile(Path file, Collection<String> newWords) throws IOException {
        String content = renderWith(file, newWords);
        if (content == null) {
            return;
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, content, StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** O conteúdo que {@link #addToFile} gravaria, ou nulo se não há nada a mudar. Não grava nada. */
    public static String renderWith(Path file, Collection<String> newWords) throws IOException {
        List<String> lines = Files.isRegularFile(file) ? new ArrayList<>(Files.readAllLines(file,
                StandardCharsets.UTF_8)) : new ArrayList<>();
        Set<String> known = new TreeSet<>(parse(lines));
        int header = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).strip().equals(ADDED_SECTION)) {
                header = i;
            }
        }
        Set<String> section = new TreeSet<>();
        List<String> head = new ArrayList<>(lines);
        if (header >= 0) {
            section.addAll(parse(lines.subList(header + 1, lines.size())));
            head = new ArrayList<>(lines.subList(0, header));
        }
        for (String w : newWords) {
            String n = normalize(w);
            if (!n.isEmpty() && !known.contains(n)) {
                section.add(n);
            }
        }
        if (header < 0 && section.isEmpty()) {
            return null;
        }
        List<String> out = new ArrayList<>(head);
        if (header < 0 && !out.isEmpty() && !out.get(out.size() - 1).isBlank()) {
            out.add("");
        }
        out.add(ADDED_SECTION);
        out.addAll(section);
        return String.join("\n", out) + "\n";
    }

    static List<String> parse(List<String> lines) {
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            String text = line;
            int hash = text.indexOf('#');
            if (hash >= 0) {
                text = text.substring(0, hash);
            }
            text = text.strip().replace("\uFEFF", "");
            if (!text.isEmpty()) {
                out.add(normalize(text));
            }
        }
        return out;
    }

    private static String normalize(String word) {
        return word.strip().toLowerCase(PT_BR).replace('\u2019', '\'');
    }
}
