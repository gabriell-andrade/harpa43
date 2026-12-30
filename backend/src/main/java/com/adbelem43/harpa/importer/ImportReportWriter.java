package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.ImportReport.IgnoredHymn;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.normalize.Suspect;
import com.adbelem43.harpa.importer.normalize.SuspectRule;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Monta o relatório em Markdown (função pura: relatório entra, texto sai). Só números, contagens e posições;
 * nunca títulos, letras ou autoria (DT-09).
 */
public final class ImportReportWriter {

    private static final String NONE = "- nenhum\n";

    private ImportReportWriter() {
    }

    public static String render(ImportReport r) {
        StringBuilder sb = new StringBuilder();
        header(sb, r);
        if (!r.success()) {
            hymnsWithReason(sb, "Ignorados", r.ignored());
            return sb.toString();
        }
        summary(sb, r);
        hymnsWithReason(sb, "Ignorados", r.ignored());
        hymnsWithReason(sb, "Removidos", r.removed());
        numbers(sb, "Atualizados", r.updated());
        structure(sb, r);
        numbers(sb, "Autoria removida", numbersWithNote(r, type -> type.startsWith("AUTORIA_")));
        numbers(sb, "Estrofe recuperada de dentro de outro bloco",
                numbersWithNote(r, "ESTROFE_RECUPERADA"::equals));
        numbers(sb, "Falha na numeração das estrofes", numbersWithNote(r, "FALHA_NUMERACAO"::equals));
        suspects(sb, r);
        return sb.toString();
    }

    /** Cabeçalho e resumo, usados também no terminal. */
    public static String summary(ImportReport r) {
        StringBuilder sb = new StringBuilder();
        header(sb, r);
        if (r.success()) {
            summary(sb, r);
        }
        return sb.toString();
    }

    private static void header(StringBuilder sb, ImportReport r) {
        sb.append("# Relatório de importação de hinos\n\n");
        sb.append("- Data/hora: ").append(r.generatedAt().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)).append('\n');
        sb.append("- Arquivo: ").append(r.file()).append('\n');
        sb.append("- Tamanho: ").append(r.fileSizeBytes()).append(" bytes\n");
        sb.append("- SHA-256: ").append(r.fileSha256()).append('\n');
        sb.append("- Status: ");
        if (r.success()) {
            sb.append("CONCLUÍDA\n");
        } else {
            sb.append("FALHOU: ").append(r.failureReason()).append("; nada foi gravado\n");
        }
        sb.append('\n');
    }

    private static void summary(StringBuilder sb, ImportReport r) {
        sb.append("## Resumo\n\n");
        sb.append("- Lidos: ").append(r.read()).append('\n');
        sb.append("- Válidos: ").append(r.valid()).append('\n');
        sb.append("- Novos: ").append(r.created().size()).append('\n');
        sb.append("- Atualizados: ").append(r.updated().size()).append('\n');
        sb.append("- Sem mudança: ").append(r.unchanged()).append('\n');
        sb.append("- Removidos: ").append(r.removed().size()).append('\n');
        sb.append("- Ignorados: ").append(r.ignored().size()).append('\n');
        sb.append("- Estrutura diferente da fonte anterior: ").append(r.structureChanges().size()).append('\n');
        sb.append("- Total em hymn: ").append(r.totalHymns()).append('\n');
        sb.append("- Total em hymn_block: ").append(r.totalBlocks()).append("\n\n");
    }

    private static void hymnsWithReason(StringBuilder sb, String title, List<IgnoredHymn> hymns) {
        sb.append("## ").append(title).append("\n\n");
        if (hymns.isEmpty()) {
            sb.append(NONE);
        }
        for (IgnoredHymn h : hymns) {
            sb.append("- ").append(h.number() == null ? "sem número" : h.number()).append(": ")
                    .append(h.reason()).append('\n');
        }
        sb.append('\n');
    }

    private static void numbers(StringBuilder sb, String title, List<Integer> numbers) {
        sb.append("## ").append(title).append("\n\n");
        if (numbers.isEmpty()) {
            sb.append(NONE);
        } else {
            sb.append("- ").append(numbers.size()).append(" hino(s): ")
                    .append(numbers.stream().map(String::valueOf).collect(Collectors.joining(", "))).append('\n');
        }
        sb.append('\n');
    }

    private static List<Integer> numbersWithNote(ImportReport r, Predicate<String> type) {
        return r.normalized().stream()
                .filter(n -> n.notes().stream().anyMatch(note -> type.test(note.type())))
                .map(n -> n.hymn().number())
                .toList();
    }

    private static void structure(StringBuilder sb, ImportReport r) {
        sb.append("## Estrutura diferente da fonte anterior\n\n");
        if (r.structureChanges().isEmpty()) {
            sb.append(NONE);
        }
        for (StructureComparison.Change c : r.structureChanges()) {
            sb.append("- Hino ").append(c.number())
                    .append(": estrofes ").append(c.before().verses()).append(" -> ").append(c.after().verses())
                    .append(", coros ").append(c.before().choruses()).append(" -> ").append(c.after().choruses())
                    .append('\n');
        }
        sb.append('\n');
    }

    private static void suspects(StringBuilder sb, ImportReport r) {
        sb.append("## Linhas suspeitas\n\n");
        Map<SuspectRule, List<Suspect>> byRule = new EnumMap<>(SuspectRule.class);
        for (NormalizedHymn n : r.normalized()) {
            for (Suspect s : n.suspects()) {
                byRule.computeIfAbsent(s.rule(), k -> new ArrayList<>()).add(s);
            }
        }
        if (byRule.isEmpty()) {
            sb.append(NONE);
            return;
        }
        for (var entry : byRule.entrySet()) {
            sb.append("### ").append(entry.getKey()).append(" (").append(entry.getValue().size()).append(")\n\n");
            for (Suspect s : entry.getValue()) {
                sb.append("- hino ").append(s.number()).append(", bloco ").append(s.groupIndex() + 1)
                        .append(", linha ").append(s.lineIndex() + 1).append('\n');
            }
            sb.append('\n');
        }
    }
}
