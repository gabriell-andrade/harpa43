package com.adbelem43.harpa.importer.source;

import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * Adaptador da fonte DanielLiberato (harpa_crista_640_hinos.json): objeto com uma chave por número de hino,
 * cada um com {@code hino} ("N - Título"), {@code coro} (texto, vazio se não houver) e {@code verses}
 * (objeto com chaves numéricas). A chave "-1" é metadado. É o único que conhece esse formato; não aplica
 * limpeza nas linhas (o {@code <br>} é tratado depois). As mensagens de erro nunca trazem o conteúdo do arquivo.
 */
public class DanielLiberatoReader implements HymnSourceReader {

    private static final String METADATA_KEY = "-1";
    private static final int FIRST_NUMBER = 1;
    private static final int LAST_NUMBER = 640;
    private static final Pattern TITLE_PREFIX = Pattern.compile("^(\\d+) - (.*)$");
    private static final Pattern NUMERIC_KEY = Pattern.compile("\\d{1,9}");

    private final JsonMapper mapper = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    @Override
    public List<SourceHymn> read(Path file) {
        JsonNode root = parse(file);
        if (root == null || !root.isObject()) {
            throw new SourceReadException(
                    "Arquivo inválido " + file + ": a raiz deveria ser um objeto com um hino por número");
        }
        requireAllNumbers(file, root);

        List<SourceHymn> hymns = new ArrayList<>();
        root.properties().stream()
                .filter(entry -> !METADATA_KEY.equals(entry.getKey()))
                .sorted(Comparator.comparing((Map.Entry<String, JsonNode> entry) -> parseKey(entry.getKey()),
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(entry -> hymns.add(readHymn(parseKey(entry.getKey()), entry.getValue())));
        return hymns;
    }

    private JsonNode parse(Path file) {
        if (file == null || !Files.exists(file)) {
            throw new SourceReadException("Arquivo não encontrado: " + file);
        }
        try (InputStream in = Files.newInputStream(file)) {
            return mapper.readTree(in);
        } catch (IOException e) {
            throw new SourceReadException("Não foi possível ler o arquivo " + file, e);
        } catch (JacksonException e) {
            // sem a causa: a mensagem do parser pode citar trechos do arquivo, e o erro vai para o log
            var location = e.getLocation();
            String where = location == null ? ""
                    : " (linha " + location.getLineNr() + ", coluna " + location.getColumnNr() + ")";
            throw new SourceReadException("JSON inválido em " + file + where);
        }
    }

    private static void requireAllNumbers(Path file, JsonNode root) {
        List<Integer> missing = IntStream.rangeClosed(FIRST_NUMBER, LAST_NUMBER)
                .filter(n -> !root.has(String.valueOf(n)))
                .boxed()
                .toList();
        if (!missing.isEmpty()) {
            throw new SourceReadException("Arquivo inválido " + file + ": faltam " + missing.size()
                    + " hino(s), o primeiro é o " + missing.get(0));
        }
    }

    private static Integer parseKey(String key) {
        return NUMERIC_KEY.matcher(key).matches() ? Integer.valueOf(key) : null;
    }

    private static SourceHymn readHymn(Integer number, JsonNode record) {
        List<String> problems = new ArrayList<>();
        if (number == null) {
            problems.add("chave que não é um número de hino");
        }
        if (!record.isObject()) {
            problems.add("registro não é um objeto");
            return new SourceHymn(number, null, List.of(), problems);
        }
        String title = readTitle(number, record.get("hino"), problems);
        return new SourceHymn(number, title, readGroups(record, problems), problems);
    }

    private static String readTitle(Integer number, JsonNode node, List<String> problems) {
        if (node == null || !node.isString() || node.stringValue().isBlank()) {
            return null;
        }
        Matcher prefix = TITLE_PREFIX.matcher(node.stringValue().strip());
        if (!prefix.matches() || !prefix.group(1).equals(String.valueOf(number))) {
            problems.add("título sem o prefixo do número do hino");
            return null;
        }
        return prefix.group(2).strip();
    }

    /** Ordem: primeira estrofe, coro (se houver), demais estrofes em ordem numérica. */
    private static List<SourceGroup> readGroups(JsonNode record, List<String> problems) {
        Map<Integer, String> verses = new TreeMap<>();
        JsonNode node = record.get("verses");
        if (node == null || !node.isObject()) {
            problems.add("campo verses ausente ou não é objeto");
        } else {
            for (var entry : node.properties()) {
                Integer label = parseKey(entry.getKey());
                if (label == null || !entry.getValue().isString()) {
                    problems.add("estrofe com número ou texto inválido");
                } else if (verses.put(label, entry.getValue().stringValue()) != null) {
                    problems.add("estrofe repetida");
                }
            }
        }

        List<SourceGroup> groups = new ArrayList<>();
        verses.forEach((label, text) -> groups.add(new SourceGroup(SourceGroupKind.VERSE, label, List.of(text))));

        JsonNode chorus = record.get("coro");
        if (chorus == null || !chorus.isString()) {
            problems.add("campo coro ausente ou não é texto");
        } else if (!chorus.stringValue().isBlank()) {
            groups.add(Math.min(1, groups.size()),
                    new SourceGroup(SourceGroupKind.CHORUS, null, List.of(chorus.stringValue())));
        }
        return groups;
    }
}
