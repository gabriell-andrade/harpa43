package com.adbelem43.harpa.importer;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gera arquivos fictícios no formato DanielLiberato (letras inventadas). */
public final class FictitiousSource {

    private final Map<String, Object> hymns = new LinkedHashMap<>();

    private FictitiousSource() {
        hymns.put("-1", Map.of("autor", "metadado fictício"));
        for (int n = 1; n <= 640; n++) {
            hymn(n, n + " - Canto Fictício " + n, "", "Estrofe inventada do canto " + n + "<br>segunda linha");
        }
    }

    public static FictitiousSource complete() {
        return new FictitiousSource();
    }

    /** Estrofes numeradas 1, 2, 3..., na ordem dada. */
    public FictitiousSource hymn(int number, String title, String chorus, String... verses) {
        Map<String, String> numbered = new LinkedHashMap<>();
        for (int i = 0; i < verses.length; i++) {
            numbered.put(String.valueOf(i + 1), verses[i]);
        }
        return hymn(number, title, chorus, numbered);
    }

    public FictitiousSource hymn(int number, String title, String chorus, Map<String, String> verses) {
        hymns.put(String.valueOf(number), Map.of("hino", title, "coro", chorus, "verses", verses));
        return this;
    }

    public FictitiousSource without(int... numbers) {
        for (int number : numbers) {
            hymns.remove(String.valueOf(number));
        }
        return this;
    }

    /** Casos usados pelos testes de importação: 7 com coro, 9 com estrofe embutida, 11, 12 e 467 rejeitados. */
    public static FictitiousSource withCases() {
        FictitiousSource source = complete()
                .hymn(7, "7 - Canto do Teste, Sim!", "Sete coro a<br>Sete coro b", "Sete um a<br>Sete um b",
                        "Sete dois a", "Sete três a", "Sete quatro a<br>Sete quatro b<br>M.N.O.")
                .hymn(9, "9 - Canto Embutido", "Nove coro a<br>2 Nove dois a<br>Nove dois b",
                        Map.of("1", "Nove um a", "3", "Nove três a"))
                .hymn(11, "Canto sem número", "", "Onze um")
                .hymn(12, "12 - Só Coro", "Apenas um coro", List.<String>of().toArray(String[]::new))
                .hymn(467, "468 - Número trocado", "", "Linha inventada");
        return source;
    }

    /** CSV da fonte anterior: 1 estrofe e nenhum coro por hino, salvo as linhas informadas ("n;estrofes;coros"). */
    public static Path writeBaseline(Path file, String... rows) {
        Map<String, String> lines = new LinkedHashMap<>();
        for (int n = 1; n <= 640; n++) {
            lines.put(String.valueOf(n), n + ";1;0");
        }
        for (String row : rows) {
            lines.put(row.substring(0, row.indexOf(';')), row);
        }
        try {
            Files.writeString(file, "numero;estrofes;coros\r\n" + String.join("\r\n", lines.values()) + "\r\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return file;
    }

    public Path write(Path file) {
        try {
            Files.writeString(file, JsonMapper.builder().build().writeValueAsString(hymns));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return file;
    }
}
