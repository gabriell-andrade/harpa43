package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.ImportReport.IgnoredHymn;
import com.adbelem43.harpa.importer.normalize.HymnNormalizer;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import com.adbelem43.harpa.importer.source.SourceHymn;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ImportReportWriterTests {

    private static SourceGroup verse(int n, String... lines) {
        return new SourceGroup(SourceGroupKind.VERSE, n, List.of(lines));
    }

    private static NormalizedHymn normalized(int number, SourceGroup... groups) {
        return (NormalizedHymn) HymnNormalizer.normalize(
                new SourceHymn(number, "Titulo secreto", List.of(groups), List.of()));
    }

    private static ImportReport fullReport() {
        var normalized = List.of(
                normalized(2, verse(1, "palavra secreta (bis)", "fim secreto. J.Ab.")),
                normalized(403, verse(1, "um secreto", "2 dois secreto"), verse(3, "tres secreto")),
                normalized(5, verse(1, "um secreto"), verse(3, "tres secreto")));
        return new ImportReport(OffsetDateTime.parse("2026-12-21T10:00:00-03:00"), "hinos.json", 123, "ABC123",
                true, null, 6, 3, List.of(2), List.of(403), 1,
                List.of(new IgnoredHymn(11, "sem título")), List.of(new IgnoredHymn(900, "não está na fonte")),
                List.of(new StructureComparison.Change(403, new Structure(2, 0), new Structure(3, 0))), 3, 9,
                normalized);
    }

    @Test
    void secoesNaOrdemDoPlano() {
        String md = ImportReportWriter.render(fullReport());
        List<String> headings = List.of("## Resumo", "## Ignorados", "## Removidos", "## Atualizados",
                "## Estrutura diferente da fonte anterior\n", "## Autoria removida", "## Estrofe recuperada",
                "## Falha na numeração", "## Linhas suspeitas");
        int previous = -1;
        for (String heading : headings) {
            int index = md.indexOf(heading);
            assertThat(index).as(heading).isGreaterThan(previous);
            previous = index;
        }
        assertThat(md).contains("Status: CONCLUÍDA").contains("SHA-256: ABC123");
    }

    @Test
    void mostraNumerosContagensEPosicoes() {
        String md = ImportReportWriter.render(fullReport());

        assertThat(md).contains("- 11: sem título").contains("- 900: não está na fonte")
                .contains("- Hino 403: estrofes 2 -> 3, coros 0 -> 0")
                .contains("## Autoria removida\n\n- 1 hino(s): 2\n")
                .contains("## Estrofe recuperada de dentro de outro bloco\n\n- 1 hino(s): 403\n")
                .contains("## Falha na numeração das estrofes\n\n- 1 hino(s): 5\n")
                .contains("- hino 2, bloco 1, linha 1");
    }

    @Test
    void naoTrazLetraTituloNemAutoria() {
        assertThat(ImportReportWriter.render(fullReport())).doesNotContain("secret", "J.Ab", "bis");
    }

    @Test
    void statusFalhouComMotivo() {
        var report = ImportReport.failure(OffsetDateTime.now(), "x.json", 0, "", "JSON inválido em x.json", 0,
                List.of());
        String md = ImportReportWriter.render(report);
        assertThat(md).contains("FALHOU: JSON inválido em x.json; nada foi gravado");
        assertThat(md).doesNotContain("## Resumo");
    }

    @Test
    void listasVaziasMostramNenhum() {
        var report = new ImportReport(OffsetDateTime.now(), "x.json", 1, "H", true, null, 0, 0, List.of(),
                List.of(), 0, List.of(), List.of(), List.of(), 0, 0, List.of());
        String md = ImportReportWriter.render(report);
        assertThat(md).contains("## Ignorados\n\n- nenhum").contains("## Removidos\n\n- nenhum")
                .contains("## Atualizados\n\n- nenhum").contains("## Linhas suspeitas\n\n- nenhum");
    }

    @Test
    void resumoParaOTerminalNaoTrazSecoesDetalhadas() {
        String summary = ImportReportWriter.summary(fullReport());
        assertThat(summary).contains("## Resumo").doesNotContain("## Atualizados");
    }
}
