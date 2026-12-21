package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.review.LotParser.ParsedLot;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.adbelem43.harpa.importer.review.ReviewFixtures.c;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.checker;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.normalize;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.source;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.v;
import static org.assertj.core.api.Assertions.assertThat;

class LotTests {

    private static List<Finding> findings() throws IOException {
        var checker = checker(OldForms.empty());
        List<Finding> all = new ArrayList<>();
        all.addAll(FindingDetector.detect(normalize(ReviewFixtures.hymnWithChorusError(601)), checker));
        all.addAll(FindingDetector.detect(normalize(source(602, "GUIA-ME P'RA SEMPRE, SENHOR",
                v(1, "alfa beta alfa", "beta , alfa trolim beta"), c("beta alfa beta"))), checker));
        return all;
    }

    @Test
    void idaEVoltaPreservaPosicaoCategoriaTrechoESugestao() throws IOException {
        List<Finding> findings = findings();
        String md = LotWriter.render("2026-12-22-01", findings);

        ParsedLot lot = LotParser.parse(md);

        assertThat(lot.errors()).isEmpty();
        assertThat(lot.batchId()).isEqualTo("2026-12-22-01");
        assertThat(lot.entries()).hasSize(findings.size());
        for (int i = 0; i < findings.size(); i++) {
            var f = findings.get(i);
            var e = lot.entries().get(i);
            assertThat(e.id()).isEqualTo(String.format("A-%04d", i + 1));
            assertThat(e.hymn()).isEqualTo(f.hymn());
            assertThat(e.block()).isEqualTo(f.block());
            assertThat(e.line()).isEqualTo(f.line());
            assertThat(e.category()).isEqualTo(f.category());
            assertThat(e.confidence()).isEqualTo(f.confidence());
            assertThat(e.excerpt()).isEqualTo(f.excerpt());
            assertThat(e.suggestion()).isEqualTo(f.suggestion() == null ? null : f.suggestion().text());
            assertThat(e.decision()).isEmpty();
            assertThat(e.correction()).isEmpty();
        }
    }

    @Test
    void cabecalhoDoCoroMostraOsBlocosDaTela() throws IOException {
        String md = LotWriter.render("L", findings());
        assertThat(md).contains("### A-0001 · hino 601 · bloco 2 (coro; na tela: 2, 4, 6, 8) · linha 1 · "
                + "PALAVRA_COLADA · alta");
        assertThat(md).contains("· título · TITULO_DUVIDOSO · alta").contains("- título da fonte: «GUIA-ME");
        assertThat(md).contains("- sugestão: revisar");
    }

    @Test
    void tituloNaoTemPosicaoDeBlocoEIdaEVoltaTambem() throws IOException {
        var lot = LotParser.parse(LotWriter.render("L", findings()));
        var title = lot.entries().stream().filter(e -> e.category() == Category.TITULO_DUVIDOSO).findFirst()
                .orElseThrow();
        assertThat(title.block()).isZero();
        assertThat(title.line()).isZero();
        assertThat(title.excerpt()).isEqualTo("Guia-me P'ra Sempre, Senhor");
        assertThat(title.suggestion()).isEqualTo("Guia-me P'ra Sempre, Senhor");
    }

    @Test
    void loteNuncaTrazALinhaInteira() throws IOException {
        String md = LotWriter.render("L", findings());
        assertThat(md).doesNotContain("beta zumboLaria alfa").doesNotContain("beta , alfa trolim beta")
                .doesNotContain("alfa beta alfa");
    }

    @Test
    void lePreenchimentoDoGerente() {
        String md = """
                # Lote de revisão L-9

                ### A-0001 · hino 601 · bloco 2 (coro; na tela: 2, 4) · linha 3 · PALAVRA_COLADA · alta
                - trecho: «zumboLaria»
                - sugestão: «zumbo Laria»
                - decisão: s
                - correção:

                ### A-0002 · hino 7 · bloco 1 · linha 1 · ORTOGRAFIA · media
                - trecho: «trolim»
                - sugestão: revisar
                - decisão: C
                - correção: «trolin»
                """;
        var lot = LotParser.parse(md);
        assertThat(lot.errors()).isEmpty();
        assertThat(lot.entries().get(0).decision()).isEqualTo("s");
        assertThat(lot.entries().get(1).decision()).isEqualTo("C");
        assertThat(lot.entries().get(1).correction()).isEqualTo("trolin");
        assertThat(lot.entries().get(1).suggestion()).isNull();
        assertThat(lot.entries().get(1).confidence()).isEqualTo(Confidence.MEDIA);
    }

    @Test
    void cabecalhoIlegivelEErro() {
        var lot = LotParser.parse("# Lote de revisão L\n\n### A-1 hino sete\n- trecho: «x»\n");
        assertThat(lot.errors()).hasSize(1);
        assertThat(lot.errors().get(0)).contains("linha 3");
        assertThat(lot.entries()).isEmpty();
    }
}
