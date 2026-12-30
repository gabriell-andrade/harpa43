package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.ImportReport.IgnoredHymn;
import com.adbelem43.harpa.importer.ImportReport.UpdatedHymn;
import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.importer.normalize.HymnValidator;
import com.adbelem43.harpa.importer.normalize.Note;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.normalize.Suspect;
import com.adbelem43.harpa.importer.normalize.SuspectRule;
import com.adbelem43.harpa.importer.text.Excerpt;
import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.HymnBlock;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Monta o relatório em Markdown (função pura: relatório entra, texto sai). Nenhuma seção mostra linha inteira de
 * hino: só trechos curtos ({@link Excerpt}).
 */
public final class ImportReportWriter {

    private static final Pattern TRAILING_QUOTES = Pattern.compile("[\"'\u201C\u201D\u2018\u2019]+$");

    private static final String NONE = "- nenhum\n";

    private ImportReportWriter() {
    }

    public static String render(ImportReport r) {
        StringBuilder sb = new StringBuilder();
        header(sb, r);
        if (!r.success()) {
            ignored(sb, r);
            return sb.toString();
        }
        summary(sb, r);
        ignored(sb, r);
        updated(sb, r);
        doubtfulTitles(sb, r);
        authorship(sb, r);
        adjustedStructure(sb, r);
        cleaning(sb, r);
        suspects(sb, r);
        return sb.toString();
    }

    /** Linhas do resumo (seções 1 e 2), usadas também no terminal. */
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
        sb.append("- Ignorados: ").append(r.ignored().size()).append('\n');
        sb.append("- Números de ").append(HymnValidator.MIN_NUMBER).append(" a ").append(HymnValidator.MAX_NUMBER)
                .append(" que não vieram: ").append(r.missingFromSource().size()).append('\n');
        sb.append("- Hinos do banco que não vieram na fonte (mantidos): ").append(r.keptOutsideSource().size())
                .append('\n');
        sb.append("- Total em hymn: ").append(r.totalHymns()).append('\n');
        sb.append("- Total em hymn_block: ").append(r.totalBlocks()).append('\n');
        sb.append("- Conta: total no banco (").append(r.totalHymns()).append(") = novos (")
                .append(r.created().size()).append(") + atualizados (").append(r.updated().size())
                .append(") + sem mudança (").append(r.unchanged()).append(") + mantidos fora da fonte (")
                .append(r.keptOutsideSource().size()).append(")\n\n");
    }

    private static void ignored(StringBuilder sb, ImportReport r) {
        sb.append("## Ignorados\n\n");
        if (r.ignored().isEmpty()) {
            sb.append(NONE);
        }
        for (IgnoredHymn i : r.ignored()) {
            sb.append("- ").append(i.number()).append(": ").append(i.reason()).append('\n');
        }
        sb.append('\n');
    }

    private static void updated(StringBuilder sb, ImportReport r) {
        sb.append("## Atualizados\n\n");
        if (r.updated().isEmpty()) {
            sb.append(NONE);
        }
        for (UpdatedHymn u : r.updated()) {
            sb.append("- Hino ").append(u.number()).append('\n');
            for (String d : u.differences()) {
                sb.append("  - ").append(d).append('\n');
            }
        }
        sb.append('\n');
    }

    private static void doubtfulTitles(StringBuilder sb, ImportReport r) {
        sb.append("## Títulos duvidosos\n\n");
        boolean any = false;
        for (NormalizedHymn n : r.normalized()) {
            if (!n.titleDoubts().isEmpty()) {
                any = true;
                sb.append("- ").append(n.hymn().number()).append(": \"").append(n.originalTitle()).append("\" -> \"")
                        .append(n.hymn().title()).append("\" (").append(String.join("; ", n.titleDoubts()))
                        .append(")\n");
            }
        }
        if (!any) {
            sb.append(NONE);
        }
        sb.append('\n');
    }

    private static void authorship(StringBuilder sb, ImportReport r) {
        sb.append("## Autoria removida\n\n");
        Map<AuthorshipKind, List<NormalizedHymn>> byKind = new EnumMap<>(AuthorshipKind.class);
        for (NormalizedHymn n : r.normalized()) {
            if (n.authorshipKind() != AuthorshipKind.NONE) {
                byKind.computeIfAbsent(n.authorshipKind(), k -> new ArrayList<>()).add(n);
            }
        }
        sb.append("- Linha própria: ").append(count(byKind, AuthorshipKind.OWN_LINE)).append('\n');
        sb.append("- Colada no fim da letra: ").append(count(byKind, AuthorshipKind.GLUED)).append('\n');
        sb.append("- Grupo próprio: ").append(count(byKind, AuthorshipKind.OWN_GROUP)).append("\n\n");

        sb.append("### Coladas no fim da letra\n\n");
        List<NormalizedHymn> glued = byKind.getOrDefault(AuthorshipKind.GLUED, List.of());
        if (glued.isEmpty()) {
            sb.append(NONE);
        }
        for (NormalizedHymn n : glued) {
            String detail = n.notes().stream().filter(note -> note.type().equals("AUTORIA_GLUED"))
                    .map(Note::detail).findFirst().orElse("");
            sb.append("- Hino ").append(n.hymn().number()).append(": ").append(gluedExcerpt(detail)).append('\n');
        }
        sb.append("\n### Demais\n\n");
        boolean any = false;
        for (AuthorshipKind kind : List.of(AuthorshipKind.OWN_LINE, AuthorshipKind.OWN_GROUP)) {
            for (NormalizedHymn n : byKind.getOrDefault(kind, List.of())) {
                any = true;
                sb.append("- ").append(n.hymn().number()).append(" -> ").append(n.author()).append(" (")
                        .append(kind == AuthorshipKind.OWN_LINE ? "linha própria" : "grupo próprio").append(")\n");
            }
        }
        if (!any) {
            sb.append(NONE);
        }
        sb.append('\n');
    }

    /** Detalhe "linha antes => linha depois" vira só o trecho que mudou: «antes» → «depois». */
    private static String gluedExcerpt(String detail) {
        int arrow = detail.indexOf(" => ");
        if (arrow < 0) {
            return "(sem detalhe)";
        }
        Excerpt.Difference diff = Excerpt.difference(detail.substring(0, arrow), detail.substring(arrow + 4));
        return diff == null ? "(sem mudança)" : "«" + diff.before().text() + "» → «" + diff.after().text() + "»";
    }

    private static int count(Map<AuthorshipKind, List<NormalizedHymn>> map, AuthorshipKind kind) {
        return map.getOrDefault(kind, List.of()).size();
    }

    private static void adjustedStructure(StringBuilder sb, ImportReport r) {
        sb.append("## Estrutura ajustada\n\n### Hinos com mais de um coro\n\n");
        boolean any = false;
        for (NormalizedHymn n : r.normalized()) {
            String sequence = chorusSequence(n.hymn().blocks());
            if (sequence != null) {
                any = true;
                sb.append("- ").append(n.hymn().number()).append(": ").append(sequence).append('\n');
            }
        }
        if (!any) {
            sb.append(NONE);
        }
        sb.append("\n### Grupos sem número fundidos ao coro\n\n");
        any = false;
        for (NormalizedHymn n : r.normalized()) {
            for (Note note : n.notes()) {
                if (note.type().equals("FUSAO_CORO")) {
                    any = true;
                    sb.append("- ").append(n.hymn().number()).append(": ").append(note.detail())
                            .append(" linha(s) fundida(s) ao coro\n");
                }
            }
        }
        if (!any) {
            sb.append(NONE);
        }
        sb.append('\n');
    }

    /** Ex.: "E C1 E C1 E C2" (E = estrofe, Cn = n-ésimo coro distinto); nulo se houver menos de 2 coros distintos. */
    static String chorusSequence(List<HymnBlock> blocks) {
        List<List<String>> distinct = new ArrayList<>();
        List<String> parts = new ArrayList<>();
        for (HymnBlock block : blocks) {
            if (block.type() == BlockType.VERSE) {
                parts.add("E");
            } else {
                int index = distinct.indexOf(block.lines());
                if (index < 0) {
                    distinct.add(block.lines());
                    index = distinct.size() - 1;
                }
                parts.add("C" + (index + 1));
            }
        }
        return distinct.size() > 1 ? String.join(" ", parts) : null;
    }

    private static void cleaning(StringBuilder sb, ImportReport r) {
        sb.append("## Limpeza aplicada\n\n");
        Map<String, Long> counts = new LinkedHashMap<>();
        List<String> quotes = new ArrayList<>();
        for (NormalizedHymn n : r.normalized()) {
            for (Note note : n.notes()) {
                counts.merge(note.type(), 1L, Long::sum);
                if (note.type().equals("ASPAS_SOLTAS")) {
                    quotes.add("- " + n.hymn().number() + ": " + quoteExcerpt(note.detail()));
                }
            }
        }
        sb.append("- Linhas com `<br>` divididas: ").append(counts.getOrDefault("BR", 0L)).append('\n');
        sb.append("- Linhas com tags removidas: ").append(counts.getOrDefault("TAG", 0L)).append('\n');
        sb.append("- Aspas soltas removidas: ").append(counts.getOrDefault("ASPAS_SOLTAS", 0L)).append('\n');
        sb.append("- Blocos vazios descartados: ").append(counts.getOrDefault("BLOCO_VAZIO", 0L)).append('\n');
        if (!quotes.isEmpty()) {
            sb.append("\n### Aspas soltas removidas\n\n");
            quotes.forEach(q -> sb.append(q).append('\n'));
        }
        sb.append('\n');
    }

    /** Aspas soltas no fim da linha: só o trecho em volta delas. */
    private static String quoteExcerpt(String line) {
        Matcher m = TRAILING_QUOTES.matcher(line);
        if (!m.find()) {
            return "«" + Excerpt.text(line, 0, 0) + "»";
        }
        return "«" + Excerpt.text(line, m.start(), m.end()) + "»";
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
            sb.append(NONE).append('\n');
            return;
        }
        for (var entry : byRule.entrySet()) {
            sb.append("### ").append(entry.getKey()).append(" (").append(entry.getValue().size()).append(")\n\n");
            sb.append(entry.getValue().stream()
                    .map(s -> "- hino " + s.number() + ", bloco " + (s.groupIndex() + 1) + ", linha "
                            + (s.lineIndex() + 1) + ": «" + Excerpt.text(s.line(), s.start(), s.end()) + "»")
                    .collect(Collectors.joining("\n")));
            sb.append("\n\n");
        }
    }
}
