package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.ImportReport.IgnoredHymn;
import com.adbelem43.harpa.importer.ImportReport.UpdatedHymn;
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

    private static SourceGroup verse(String... lines) {
        return new SourceGroup(SourceGroupKind.VERSE, 1, List.of(lines));
    }

    private static SourceGroup chorus(String line) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, List.of(line));
    }

    private static List<NormalizedHymn> normalizedFictitious() {
        return List.of(
                new SourceHymn(2, "Canto sem coro", List.of(verse("Fim do canto sem coro. J.Ab.")), List.of()),
                new SourceHymn(3, "Dois coros",
                        List.of(verse("um"), chorus("primeiro"), verse("dois"), chorus("segundo")), List.of()))
                .stream()
                .map(HymnNormalizer::normalize)
                .map(NormalizedHymn.class::cast)
                .toList();
    }

    private static ImportReport fullReport() {
        var normalized = normalizedFictitious();
        return new ImportReport(OffsetDateTime.parse("2026-12-21T10:00:00-03:00"), "hinos.json", 123, "ABC123",
                true, null, 16, 11, List.of(1, 2), List.of(new UpdatedHymn(7, List.of("título: \"A\" -> \"B\""))),
                3, List.of(new IgnoredHymn(0, "número inválido: 0")), List.of(8, 9), List.of(467), 6, 20,
                normalized);
    }

    @Test
    void secoesNaOrdemDoPlano() {
        String md = ImportReportWriter.render(fullReport());
        List<String> headings = List.of("## Resumo", "## Ignorados", "## Atualizados",
                "## Autoria removida", "## Estrutura ajustada", "## Limpeza aplicada", "## Linhas suspeitas");
        int previous = -1;
        for (String heading : headings) {
            int index = md.indexOf(heading);
            assertThat(index).as(heading).isGreaterThan(previous);
            previous = index;
        }
        assertThat(md).contains("Status: CONCLUÍDA").contains("SHA-256: ABC123");
    }

    @Test
    void contaDoTotalExplicita() {
        String md = ImportReportWriter.render(fullReport());
        assertThat(md).contains("total no banco (6) = novos (2) + atualizados (1) + sem mudança (3)"
                + " + mantidos fora da fonte (1)");
    }

    @Test
    void mostraAtualizadosIgnoradosEAutoria() {
        String md = ImportReportWriter.render(fullReport());
        assertThat(md).contains("- Hino 7").contains("título: \"A\" -> \"B\"");
        assertThat(md).contains("- 0: número inválido: 0");
        assertThat(md).contains("### Coladas no fim da letra").contains("Hino 2: J.Ab.");
        assertThat(md).contains("- 3: E C1 E C2");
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
        assertThat(md).contains("## Ignorados\n\n- nenhum").contains("## Atualizados\n\n- nenhum")
                .contains("## Linhas suspeitas\n\n- nenhum");
    }

    @Test
    void resumoParaOTerminalNaoTrazSecoesDetalhadas() {
        String summary = ImportReportWriter.summary(fullReport());
        assertThat(summary).contains("## Resumo").doesNotContain("## Atualizados");
    }
}
