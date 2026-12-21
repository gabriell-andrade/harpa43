package com.adbelem43.harpa.importer.correction;

import com.adbelem43.harpa.importer.correction.Corrections.Accepted;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import com.adbelem43.harpa.importer.normalize.HymnValidator;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Leitura (com validação estrita), escrita estável e formatação do {@code correcoes.json}. Arquivo malformado
 * (JSON inválido, campo obrigatório faltando, tipo errado, campo desconhecido, número fora de 1..640) vira
 * {@link CorrectionsFileException} com mensagem clara. A escrita ordena por hino, bloco e linha (mantendo a ordem
 * relativa na mesma linha), com 2 espaços, UTF-8 sem BOM e {@code \n}.
 */
public final class CorrectionsFile {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private static final Set<String> ROOT = Set.of("versao", "titulos", "correcoes", "aceitos");
    private static final Set<String> TITLE = Set.of("hino", "de", "para", "motivo", "lote");
    private static final Set<String> TEXT =
            Set.of("hino", "bloco", "linha", "de", "para", "ocorrencia", "motivo", "lote");
    private static final Set<String> ACCEPTED = Set.of("hino", "bloco", "linha", "categoria", "trecho", "lote");

    private CorrectionsFile() {
    }

    public static Corrections read(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            throw new CorrectionsFileException("Arquivo de correções não encontrado: " + file);
        }
        String content;
        try {
            content = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CorrectionsFileException("Não foi possível ler " + file + ": " + e.getMessage(), e);
        }
        return parse(content, String.valueOf(file));
    }

    /** Lê o arquivo se existir; sem arquivo, devolve correções vazias. */
    public static Corrections readIfExists(Path file) {
        return file != null && Files.isRegularFile(file) ? read(file) : Corrections.empty();
    }

    public static Corrections parse(String json, String origin) {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (JacksonException e) {
            var location = e.getLocation();
            String where = location == null ? ""
                    : " (linha " + location.getLineNr() + ", coluna " + location.getColumnNr() + ")";
            throw new CorrectionsFileException("JSON inválido em " + origin + where, e);
        }
        if (root == null || !root.isObject()) {
            throw error(origin, "a raiz deveria ser um objeto");
        }
        checkFields(root, ROOT, origin, "raiz");
        JsonNode version = require(root, "versao", origin, "raiz");
        if (!version.isIntegralNumber() || version.intValue() != Corrections.VERSION) {
            throw error(origin, "versao deve ser " + Corrections.VERSION);
        }
        List<TitleCorrection> titles = array(root, "titulos", origin).stream().map(n -> {
            String where = "titulos";
            checkFields(n, TITLE, origin, where);
            return new TitleCorrection(number(n, "hino", origin, where), text(n, "de", false, origin, where),
                    text(n, "para", true, origin, where), optional(n, "motivo", origin, where),
                    optional(n, "lote", origin, where));
        }).toList();
        List<TextCorrection> corrections = array(root, "correcoes", origin).stream().map(n -> {
            String where = "correcoes";
            checkFields(n, TEXT, origin, where);
            int occurrence = n.has("ocorrencia") ? positive(n, "ocorrencia", origin, where) : 1;
            return new TextCorrection(number(n, "hino", origin, where), positive(n, "bloco", origin, where),
                    positive(n, "linha", origin, where), text(n, "de", false, origin, where),
                    text(n, "para", true, origin, where), occurrence, optional(n, "motivo", origin, where),
                    optional(n, "lote", origin, where));
        }).toList();
        List<Accepted> accepted = array(root, "aceitos", origin).stream().map(n -> {
            String where = "aceitos";
            checkFields(n, ACCEPTED, origin, where);
            return new Accepted(number(n, "hino", origin, where), positive(n, "bloco", origin, where),
                    positive(n, "linha", origin, where), text(n, "categoria", false, origin, where),
                    text(n, "trecho", false, origin, where), optional(n, "lote", origin, where));
        }).toList();
        return new Corrections(titles, corrections, accepted);
    }

    /** Grava de forma estável: arquivo temporário ao lado e troca no fim. */
    public static void write(Path file, Corrections corrections) {
        String content = render(corrections);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new CorrectionsFileException("Não foi possível gravar " + file + ": " + e.getMessage(), e);
        }
    }

    /** Texto estável do arquivo (ordenação estável por hino, bloco e linha). */
    public static String render(Corrections c) {
        List<TitleCorrection> titles = c.titles().stream()
                .sorted(Comparator.comparingInt(TitleCorrection::hymn)).toList();
        List<TextCorrection> texts = c.corrections().stream()
                .sorted(Comparator.comparingInt(TextCorrection::hymn).thenComparingInt(TextCorrection::block)
                        .thenComparingInt(TextCorrection::line)).toList();
        List<Accepted> accepted = c.accepted().stream()
                .sorted(Comparator.comparingInt(Accepted::hymn).thenComparingInt(Accepted::block)
                        .thenComparingInt(Accepted::line)).toList();
        StringBuilder sb = new StringBuilder("{\n  \"versao\": " + Corrections.VERSION + ",\n");
        sb.append("  \"titulos\": ");
        items(sb, titles.stream().map(t -> object(
                field("hino", t.hymn()), field("de", t.from()), field("para", t.to()),
                field("motivo", t.reason()), field("lote", t.batch()))).toList());
        sb.append(",\n  \"correcoes\": ");
        items(sb, texts.stream().map(t -> object(
                field("hino", t.hymn()), field("bloco", t.block()), field("linha", t.line()),
                field("de", t.from()), field("para", t.to()), field("ocorrencia", t.occurrence()),
                field("motivo", t.reason()), field("lote", t.batch()))).toList());
        sb.append(",\n  \"aceitos\": ");
        items(sb, accepted.stream().map(a -> object(
                field("hino", a.hymn()), field("bloco", a.block()), field("linha", a.line()),
                field("categoria", a.category()), field("trecho", a.excerpt()),
                field("lote", a.batch()))).toList());
        sb.append("\n}\n");
        return sb.toString();
    }

    private static void items(StringBuilder sb, List<String> objects) {
        if (objects.isEmpty()) {
            sb.append("[]");
            return;
        }
        sb.append("[\n");
        for (int i = 0; i < objects.size(); i++) {
            sb.append("    ").append(objects.get(i)).append(i < objects.size() - 1 ? ",\n" : "\n");
        }
        sb.append("  ]");
    }

    private static String object(String... fields) {
        StringBuilder sb = new StringBuilder("{ ");
        boolean first = true;
        for (String f : fields) {
            if (f == null) {
                continue;
            }
            sb.append(first ? "" : ", ").append(f);
            first = false;
        }
        return sb.append(" }").toString();
    }

    private static String field(String name, int value) {
        return "\"" + name + "\": " + value;
    }

    private static String field(String name, String value) {
        return value == null ? null : "\"" + name + "\": " + quote(value);
    }

    private static String quote(String value) {
        return MAPPER.writeValueAsString(value);
    }

    // ---- leitura ----

    private static List<JsonNode> array(JsonNode root, String name, String origin) {
        JsonNode node = require(root, name, origin, "raiz");
        if (!node.isArray()) {
            throw error(origin, "\"" + name + "\" deveria ser uma lista");
        }
        List<JsonNode> out = new java.util.ArrayList<>();
        for (JsonNode item : node) {
            if (!item.isObject()) {
                throw error(origin, "item de \"" + name + "\" deveria ser um objeto");
            }
            out.add(item);
        }
        return out;
    }

    private static JsonNode require(JsonNode node, String field, String origin, String where) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw error(origin, "campo obrigatório \"" + field + "\" faltando em " + where);
        }
        return value;
    }

    private static void checkFields(JsonNode node, Set<String> allowed, String origin, String where) {
        for (String name : node.propertyNames()) {
            if (!allowed.contains(name)) {
                throw error(origin, "campo desconhecido \"" + name + "\" em " + where);
            }
        }
    }

    private static int number(JsonNode node, String field, String origin, String where) {
        JsonNode value = require(node, field, origin, where);
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw error(origin, "\"" + field + "\" deve ser um inteiro em " + where);
        }
        int n = value.intValue();
        if (n < HymnValidator.MIN_NUMBER || n > HymnValidator.MAX_NUMBER) {
            throw error(origin, "hino fora de " + HymnValidator.MIN_NUMBER + ".." + HymnValidator.MAX_NUMBER
                    + " em " + where + ": " + n);
        }
        return n;
    }

    private static int positive(JsonNode node, String field, String origin, String where) {
        JsonNode value = require(node, field, origin, where);
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1) {
            throw error(origin, "\"" + field + "\" deve ser um inteiro maior que zero em " + where);
        }
        return value.intValue();
    }

    private static String text(JsonNode node, String field, boolean allowEmpty, String origin, String where) {
        JsonNode value = require(node, field, origin, where);
        if (!value.isString()) {
            throw error(origin, "\"" + field + "\" deve ser texto em " + where);
        }
        String s = value.stringValue();
        if (!allowEmpty && s.isEmpty()) {
            throw error(origin, "\"" + field + "\" não pode ser vazio em " + where);
        }
        return s;
    }

    private static String optional(JsonNode node, String field, String origin, String where) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isString()) {
            throw error(origin, "\"" + field + "\" deve ser texto em " + where);
        }
        return value.stringValue();
    }

    private static CorrectionsFileException error(String origin, String message) {
        return new CorrectionsFileException("Arquivo de correções malformado (" + origin + "): " + message);
    }
}
