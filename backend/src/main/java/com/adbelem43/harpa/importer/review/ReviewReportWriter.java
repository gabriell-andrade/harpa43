package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.ImportReportWriter;
import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
import com.adbelem43.harpa.importer.report.ReportHistory;
import com.adbelem43.harpa.importer.review.ReviewState.Row;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Relatório da revisão em Markdown (função pura): tabela por categoria com brutos (antes), corrigidos, aceitos,
 * formas antigas e pendentes (depois), correções aplicadas, sem efeito e inválidas (posição e trecho), decisões
 * incorporadas e obsoletas, e o lote gerado. A linha de data usa o prefixo de {@link ReportHistory}.
 */
public final class ReviewReportWriter {

    private static final String NONE = "- nenhum\n";

    /**
     * @param lotFindings quantos achados entraram no lote gerado (0 se não houve lote)
     * @param lotHymns    de quantos hinos
     */
    public record Input(OffsetDateTime at, ReviewState.State state, List<CorrectionOutcome> applied,
                        List<CorrectionOutcome> notApplied, List<String> incorporated, List<String> obsolete,
                        String lotBatchId, int lotFindings, int lotHymns) {
    }

    private ReviewReportWriter() {
    }

    public static String render(Input in) {
        StringBuilder sb = new StringBuilder("# Relatório da revisão das letras\n\n");
        sb.append(ReportHistory.DATE_LINE_PREFIX).append(' ')
                .append(in.at().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)).append("\n\n");

        sb.append("## Achados por categoria\n\n");
        sb.append("| Categoria | Brutos (antes) | Corrigidos | Aceitos | Formas antigas | Pendentes (depois) |\n");
        sb.append("|---|---|---|---|---|---|\n");
        long[] total = new long[5];
        for (Row r : in.state().rows()) {
            sb.append("| ").append(r.category()).append(" | ").append(r.raw()).append(" | ").append(r.corrected())
                    .append(" | ").append(r.accepted()).append(" | ").append(r.oldForms()).append(" | ")
                    .append(r.pending()).append(" |\n");
            total[0] += r.raw();
            total[1] += r.corrected();
            total[2] += r.accepted();
            total[3] += r.oldForms();
            total[4] += r.pending();
        }
        sb.append("| **Total** | ").append(total[0]).append(" | ").append(total[1]).append(" | ").append(total[2])
                .append(" | ").append(total[3]).append(" | ").append(total[4]).append(" |\n\n");

        sb.append("## Correções\n\n");
        sb.append("- Aplicadas: ").append(in.applied().size()).append('\n');
        long invalid = in.notApplied().stream().filter(o -> o.status() == CorrectionOutcome.Status.INVALID).count();
        sb.append("- Sem efeito: ").append(in.notApplied().size() - invalid).append('\n');
        sb.append("- Inválidas: ").append(invalid).append("\n\n");
        sb.append("### Sem efeito ou inválidas (não aplicadas)\n\n");
        if (in.notApplied().isEmpty()) {
            sb.append(NONE);
        }
        in.notApplied().forEach(o -> sb.append("- ").append(ImportReportWriter.describe(o)).append(" — ")
                .append(o.reason()).append('\n'));
        sb.append('\n');

        sb.append("## Decisões incorporadas nesta execução\n\n");
        list(sb, in.incorporated());
        sb.append("\n## Decisões obsoletas\n\n");
        list(sb, in.obsolete());

        sb.append("\n## Lote gerado\n\n");
        if (in.lotFindings() == 0) {
            sb.append("- nenhum lote (sem pendência no filtro)\n");
        } else {
            sb.append("- Lote ").append(in.lotBatchId()).append(": ").append(in.lotFindings())
                    .append(" achados em ").append(in.lotHymns()).append(" hinos\n");
        }
        return sb.toString();
    }

    private static void list(StringBuilder sb, List<String> items) {
        if (items.isEmpty()) {
            sb.append(NONE);
        }
        items.forEach(i -> sb.append("- ").append(i).append('\n'));
    }
}
