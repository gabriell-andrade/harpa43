package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
import com.adbelem43.harpa.importer.correction.CorrectionOutcome.Status;
import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.report.ReportHistory;
import com.adbelem43.harpa.importer.review.ReviewReportWriter.Input;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;

import static com.adbelem43.harpa.importer.review.ReviewFixtures.checker;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.normalize;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.source;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.v;
import static org.assertj.core.api.Assertions.assertThat;

class ReviewReportWriterTests {

    private static Input input(String date, String body) throws IOException {
        var src = source(601, "TITULO", v(1, "alfa beta alfaBeta gama", "alfa tolim beta"));
        var bare = checker(OldForms.empty());
        var state = ReviewState.compute(List.of(normalize(src)), List.of(normalize(src)), Corrections.empty(), bare,
                bare);
        var bad = new TextCorrection(601, 9, 1, "alfa", "beta", 1, null, null);
        var whole = new TextCorrection(601, 1, 2, "alfa tolim beta", "x", 1, null, null);
        return new Input(OffsetDateTime.parse(date), state, List.of(),
                List.of(CorrectionOutcome.of(Status.NO_EFFECT, "bloco 9 não existe", bad),
                        CorrectionOutcome.of(Status.INVALID, "o trecho a trocar é a linha inteira", whole)),
                List.of("A-0001 S (hino 601, PALAVRA_COLADA)"), List.of("A-0002 (hino 7, bloco 1, linha 1, "
                        + "ORTOGRAFIA): achado não existe mais"), "2026-12-22-01", 3, 1);
    }

    @Test
    void tabelaComAsCincoColunasEOsDemaisBlocos() throws IOException {
        String md = ReviewReportWriter.render(input("2026-12-22T10:00:00-03:00", ""));

        assertThat(md).contains("| Categoria | Brutos (antes) | Corrigidos | Aceitos | Formas antigas | Pendentes (depois) |")
                .contains("| PALAVRA_COLADA | 1 | 0 | 0 | 0 | 1 |")
                .contains("| ORTOGRAFIA | 3 | 0 | 0 | 0 | 3 |")
                .contains("| **Total** | 4 | 0 | 0 | 0 | 4 |");
        assertThat(md).contains("- Sem efeito: 1").contains("- Inválidas: 1")
                .contains("hino 601, bloco 9, linha 1: «alfa» → «beta» — bloco 9 não existe")
                .contains("## Decisões incorporadas nesta execução").contains("A-0001 S")
                .contains("## Decisões obsoletas").contains("achado não existe mais")
                .contains("- Lote 2026-12-22-01: 3 achados em 1 hinos");
    }

    @Test
    void nenhumaLinhaInteiraNoRelatorio() throws IOException {
        String md = ReviewReportWriter.render(input("2026-12-22T10:00:00-03:00", ""));
        assertThat(md).doesNotContain("alfa tolim beta").doesNotContain("alfa beta alfaBeta gama");
    }

    @Test
    void usaOPrefixoDeDataDoHistoricoParaComparar() throws IOException {
        String a = ReviewReportWriter.render(input("2026-12-22T10:00:00-03:00", ""));
        String b = ReviewReportWriter.render(input("2026-12-23T11:30:00-03:00", ""));
        assertThat(a).isNotEqualTo(b).contains(ReportHistory.DATE_LINE_PREFIX);
        assertThat(ReportHistory.withoutDate(a)).isEqualTo(ReportHistory.withoutDate(b));
    }

    @Test
    void semLoteDizNenhum() throws IOException {
        var in = input("2026-12-22T10:00:00-03:00", "");
        var none = new Input(in.at(), in.state(), List.of(), List.of(), List.of(), List.of(), null, 0, 0);
        String md = ReviewReportWriter.render(none);
        assertThat(md).contains("nenhum lote (sem pendência no filtro)").contains("## Decisões obsoletas\n\n- nenhum");
    }
}
