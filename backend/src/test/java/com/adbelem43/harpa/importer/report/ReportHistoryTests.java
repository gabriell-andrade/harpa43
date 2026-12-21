package com.adbelem43.harpa.importer.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReportHistoryTests {

    private static final LocalDateTime T1 = LocalDateTime.of(2026, 12, 21, 10, 0, 0);
    private static final LocalDateTime T2 = LocalDateTime.of(2026, 12, 21, 11, 0, 0);

    private static String report(String date, String body) {
        return "# Relatório\n\n- Data/hora: " + date + "\n- Corpo: " + body + "\n";
    }

    private static List<String> history(Path dir) throws IOException {
        try (var files = Files.list(dir)) {
            return files.map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void primeiraExecucaoGravaHistoricoEFixo(@TempDir Path dir) throws IOException {
        Path fixed = dir.resolve("fixo.md");
        var r = ReportHistory.save(report("a", "um"), dir.resolve("h"), "rel", fixed, false, false, T1);

        assertThat(history(dir.resolve("h"))).containsExactly("rel-20261221-100000.md");
        assertThat(r.historyFile()).isNotNull();
        assertThat(r.fixedUpdated()).isTrue();
        assertThat(Files.readString(fixed)).contains("Corpo: um");
    }

    @Test
    void igualAoUltimoIgnorandoADataNaoGravaNada(@TempDir Path dir) throws IOException {
        Path fixed = dir.resolve("fixo.md");
        ReportHistory.save(report("a", "um"), dir.resolve("h"), "rel", fixed, true, false, T1);
        var r = ReportHistory.save(report("b outra data", "um"), dir.resolve("h"), "rel", fixed, true, false, T2);

        assertThat(r.historyFile()).isNull();
        assertThat(r.message()).contains("sem mudanças desde rel-20261221-100000.md");
        assertThat(history(dir.resolve("h"))).hasSize(1);
        assertThat(Files.readString(fixed)).contains("Data/hora: a");
    }

    @Test
    void fixoSoMudaQuandoHouveMudanca(@TempDir Path dir) throws IOException {
        Path fixed = dir.resolve("fixo.md");
        ReportHistory.save(report("a", "um"), dir.resolve("h"), "rel", fixed, true, false, T1);

        // conteúdo diferente, mas sem mudança nos dados: vai para o histórico, o fixo fica
        var semMudanca = ReportHistory.save(report("b", "dois"), dir.resolve("h"), "rel", fixed, false, false, T2);
        assertThat(semMudanca.historyFile()).isNotNull();
        assertThat(semMudanca.fixedUpdated()).isFalse();
        assertThat(Files.readString(fixed)).contains("Corpo: um");
        assertThat(history(dir.resolve("h"))).hasSize(2);

        // com mudança, o fixo é atualizado
        var comMudanca = ReportHistory.save(report("c", "tres"), dir.resolve("h"), "rel", fixed, true, false,
                T2.plusHours(1));
        assertThat(comMudanca.fixedUpdated()).isTrue();
        assertThat(Files.readString(fixed)).contains("Corpo: tres");
    }

    @Test
    void falhaVaiParaOHistoricoMasNaoSubstituiOFixo(@TempDir Path dir) throws IOException {
        Path fixed = dir.resolve("fixo.md");
        ReportHistory.save(report("a", "ok"), dir.resolve("h"), "rel", fixed, true, false, T1);

        var r = ReportHistory.save(report("b", "FALHOU"), dir.resolve("h"), "rel", fixed, true, true, T2);

        assertThat(r.historyFile()).isNotNull();
        assertThat(r.fixedUpdated()).isFalse();
        assertThat(Files.readString(fixed)).contains("Corpo: ok");
        assertThat(history(dir.resolve("h"))).hasSize(2);
    }

    @Test
    void falhaSemFixoNaoCriaOFixo(@TempDir Path dir) throws IOException {
        Path fixed = dir.resolve("fixo.md");
        var r = ReportHistory.save(report("a", "FALHOU"), dir.resolve("h"), "rel", fixed, false, true, T1);

        assertThat(r.fixedUpdated()).isFalse();
        assertThat(fixed).doesNotExist();
        assertThat(history(dir.resolve("h"))).hasSize(1);
    }

    @Test
    void mesmoSegundoComConteudoDiferenteNaoSobrescreve(@TempDir Path dir) throws IOException {
        Path fixed = dir.resolve("fixo.md");
        ReportHistory.save(report("a", "um"), dir.resolve("h"), "rel", fixed, false, false, T1);
        ReportHistory.save(report("a", "dois"), dir.resolve("h"), "rel", fixed, false, false, T1);

        assertThat(history(dir.resolve("h"))).containsExactly("rel-20261221-100000-1.md", "rel-20261221-100000.md");
        // o mais recente é o "-1": repetir o segundo conteúdo não grava de novo
        var again = ReportHistory.save(report("z", "dois"), dir.resolve("h"), "rel", fixed, false, false, T1);
        assertThat(again.historyFile()).isNull();
    }

    @Test
    void fixoFaltandoEhRecriadoMesmoSemMudancaNoConteudo(@TempDir Path dir) throws IOException {
        Path fixed = dir.resolve("fixo.md");
        ReportHistory.save(report("a", "um"), dir.resolve("h"), "rel", fixed, true, false, T1);
        Files.delete(fixed);

        var r = ReportHistory.save(report("b", "um"), dir.resolve("h"), "rel", fixed, false, false, T2);

        assertThat(r.historyFile()).isNull();
        assertThat(r.fixedUpdated()).isTrue();
        assertThat(fixed).exists();
    }
}
