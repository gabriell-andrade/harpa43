package com.adbelem43.harpa.importer.source;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador da fonte Adonias1992 (hinos-v3.json): lista de {n, title, groups[{type v|c, num, lines}]}.
 * É o único que conhece esse formato; não aplica nenhuma regra de limpeza.
 */
public class AdoniasV3Reader implements HymnSourceReader {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Override
    public List<SourceHymn> read(Path file) {
        if (file == null || !Files.exists(file)) {
            throw new SourceReadException("Arquivo não encontrado: " + file);
        }
        JsonNode root;
        try (InputStream in = Files.newInputStream(file)) {
            root = mapper.readTree(in);
        } catch (IOException e) {
            throw new SourceReadException("Não foi possível ler o arquivo " + file + ": " + e.getMessage(), e);
        } catch (JacksonException e) {
            var location = e.getLocation();
            String where = location == null ? ""
                    : " (linha " + location.getLineNr() + ", coluna " + location.getColumnNr() + ")";
            throw new SourceReadException("JSON inválido em " + file + where, e);
        }
        if (root == null || !root.isArray()) {
            throw new SourceReadException("Formato inesperado em " + file + ": a raiz deveria ser uma lista de hinos");
        }
        List<SourceHymn> hymns = new ArrayList<>();
        for (JsonNode record : root) {
            hymns.add(readHymn(record));
        }
        return hymns;
    }

    private SourceHymn readHymn(JsonNode record) {
        List<String> problems = new ArrayList<>();
        if (!record.isObject()) {
            problems.add("registro não é um objeto");
            return new SourceHymn(null, null, List.of(), problems);
        }
        JsonNode n = record.get("n");
        Integer number = null;
        if (n != null && n.isIntegralNumber() && n.canConvertToInt()) {
            number = n.intValue();
        } else {
            problems.add("campo n ausente ou não inteiro");
        }
        JsonNode t = record.get("title");
        String title = t != null && t.isString() ? t.stringValue() : null;

        List<SourceGroup> groups = new ArrayList<>();
        JsonNode g = record.get("groups");
        if (g == null || !g.isArray()) {
            problems.add("campo groups ausente ou não é lista");
        } else {
            int index = 0;
            for (JsonNode group : g) {
                index++;
                readGroup(group, index, groups, problems);
            }
        }
        return new SourceHymn(number, title, groups, problems);
    }

    private void readGroup(JsonNode group, int index, List<SourceGroup> groups, List<String> problems) {
        if (!group.isObject()) {
            problems.add("grupo " + index + " não é um objeto");
            return;
        }
        JsonNode type = group.get("type");
        String typeText = type != null && type.isString() ? type.stringValue() : null;
        SourceGroupKind kind = "v".equals(typeText) ? SourceGroupKind.VERSE
                : "c".equals(typeText) ? SourceGroupKind.CHORUS : null;
        if (kind == null) {
            problems.add("grupo " + index + ": tipo desconhecido: " + typeText);
            return;
        }
        JsonNode lines = group.get("lines");
        if (lines == null || !lines.isArray()) {
            problems.add("grupo " + index + ": lines não é lista");
            return;
        }
        List<String> out = new ArrayList<>();
        for (JsonNode line : lines) {
            if (!line.isString()) {
                problems.add("grupo " + index + ": linha que não é texto");
                return;
            }
            out.add(line.stringValue());
        }
        JsonNode num = group.get("num");
        Integer label = num != null && num.isIntegralNumber() && num.canConvertToInt() ? num.intValue() : null;
        groups.add(new SourceGroup(kind, label, out));
    }
}
