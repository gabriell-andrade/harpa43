package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.source.SourceReadException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê o CSV {@code numero;estrofes;coros} com a estrutura dos hinos na fonte anterior (DT-07). */
public final class StructureBaseline {

    private static final String HEADER = "numero;estrofes;coros";
    private static final Pattern ROW = Pattern.compile("(\\d{1,3});(\\d{1,3});(\\d{1,3})");
    private static final int HYMNS = 640;

    private StructureBaseline() {
    }

    /** @throws SourceReadException arquivo ausente, ilegível ou incompleto; a mensagem não traz o conteúdo */
    public static Map<Integer, Structure> read(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            throw new SourceReadException("Arquivo da estrutura anterior não encontrado: " + file);
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SourceReadException("Não foi possível ler o arquivo da estrutura anterior " + file, e);
        }
        if (lines.isEmpty() || !lines.get(0).replace("\uFEFF", "").strip().equals(HEADER)) {
            throw invalid(file, "cabeçalho esperado " + HEADER);
        }
        Map<Integer, Structure> result = new LinkedHashMap<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty()) {
                continue;
            }
            Matcher row = ROW.matcher(line);
            if (!row.matches()) {
                throw invalid(file, "linha " + (i + 1));
            }
            int number = Integer.parseInt(row.group(1));
            Structure structure = new Structure(Integer.parseInt(row.group(2)), Integer.parseInt(row.group(3)));
            if (number < 1 || number > HYMNS || result.put(number, structure) != null) {
                throw invalid(file, "número fora da faixa ou repetido na linha " + (i + 1));
            }
        }
        if (result.size() != HYMNS) {
            throw invalid(file, "esperados " + HYMNS + " hinos, há " + result.size());
        }
        return result;
    }

    private static SourceReadException invalid(Path file, String detail) {
        return new SourceReadException("Arquivo da estrutura anterior inválido " + file + ": " + detail);
    }
}
