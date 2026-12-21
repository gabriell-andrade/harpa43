package com.adbelem43.harpa.importer.report;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Histórico de relatórios (lição da 004): cada execução com conteúdo novo gera {@code <prefixo>-aaaaMMdd-HHmmss.md}
 * na pasta do histórico; execução igual ao relatório mais recente (ignorando a linha de data) não grava nada; o
 * arquivo fixo só é substituído quando houve mudança (ou quando ainda não existe), e nunca por uma falha.
 */
public final class ReportHistory {

    /** Linhas que começam assim são ignoradas na comparação. */
    public static final String DATE_LINE_PREFIX = "- Data/hora:";

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /**
     * @param historyFile arquivo novo do histórico (nulo se nada foi gravado)
     * @param fixedUpdated se o arquivo fixo foi gravado nesta execução
     * @param message     resumo para o terminal
     */
    public record Result(Path historyFile, boolean fixedUpdated, String message) {
    }

    private ReportHistory() {
    }

    public static Result save(String content, Path historyDir, String prefix, Path fixedFile, boolean hadChanges,
                              boolean failure, LocalDateTime now) throws IOException {
        Files.createDirectories(historyDir);
        Path latest = latest(historyDir, prefix);
        if (latest != null
                && withoutDate(Files.readString(latest, StandardCharsets.UTF_8)).equals(withoutDate(content))) {
            boolean fixed = !failure && writeFixedIfMissing(content, fixedFile);
            return new Result(null, fixed, "sem mudanças desde " + latest.getFileName());
        }
        Path target = historyDir.resolve(prefix + "-" + STAMP.format(now) + ".md");
        for (int i = 1; Files.exists(target); i++) {
            target = historyDir.resolve(prefix + "-" + STAMP.format(now) + "-" + i + ".md");
        }
        Files.writeString(target, content, StandardCharsets.UTF_8);
        boolean update = !failure && (hadChanges || !Files.exists(fixedFile));
        if (update) {
            writeFixed(content, fixedFile);
        }
        return new Result(target, update, "relatório gravado em " + target.getFileName());
    }

    /** Conteúdo sem as linhas de data. */
    public static String withoutDate(String content) {
        return content.lines().filter(l -> !l.startsWith(DATE_LINE_PREFIX)).collect(Collectors.joining("\n"));
    }

    private static Path latest(Path dir, String prefix) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> sorted = files
                    .filter(p -> p.getFileName().toString().startsWith(prefix + "-")
                            && p.getFileName().toString().endsWith(".md"))
                    .sorted(java.util.Comparator.comparing(p -> {
                        String name = p.getFileName().toString();
                        return name.substring(0, name.length() - ".md".length());
                    })).toList();
            return sorted.isEmpty() ? null : sorted.get(sorted.size() - 1);
        }
    }

    private static boolean writeFixedIfMissing(String content, Path fixedFile) throws IOException {
        if (Files.exists(fixedFile)) {
            return false;
        }
        writeFixed(content, fixedFile);
        return true;
    }

    private static void writeFixed(String content, Path fixedFile) throws IOException {
        Path parent = fixedFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(fixedFile, content, StandardCharsets.UTF_8);
    }
}
