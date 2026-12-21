package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.Corrections.Accepted;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import com.adbelem43.harpa.importer.correction.CorrectionsFile;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.adbelem43.harpa.importer.review.ReviewFixtures.c;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.checker;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.normalize;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.source;
import static com.adbelem43.harpa.importer.review.ReviewFixtures.v;
import static org.assertj.core.api.Assertions.assertThat;

class DecisionIncorporatorTests {

    private static final String TITLE = "GUIA-ME P'RA SEMPRE, SENHOR";

    /** A-0001 coro colado (601); A-0002 título (602); A-0003 e A-0004 ortografia em 602. */
    private static List<Finding> findings() throws IOException {
        var checker = checker(OldForms.empty());
        List<Finding> all = new ArrayList<>();
        all.addAll(FindingDetector.detect(normalize(ReviewFixtures.hymnWithChorusError(601)), checker));
        all.addAll(FindingDetector.detect(normalize(source(602, TITLE, v(1, "alfa beta alfa",
                "alfa trolim beta", "beta alfa tolim"), c("beta alfa beta"))), checker));
        return all;
    }

    private static String fill(String md, String id, String decision, String correction) {
        int at = md.indexOf("### " + id);
        int d = md.indexOf("- decisão:", at);
        int c = md.indexOf("- correção:", d);
        int cEnd = md.indexOf('\n', c);
        return md.substring(0, d) + "- decisão: " + decision + "\n- correção: " + correction
                + md.substring(cEnd);
    }

    private static DecisionIncorporator.Result run(String md, Corrections current) throws IOException {
        return DecisionIncorporator.incorporate(LotParser.parse(md), findings(), current, "2026-12-22-01");
    }

    private static String lot() throws IOException {
        return LotWriter.render("2026-12-22-01", findings());
    }

    @Test
    void sugestaoVirouCorrecaoDeTextoUnicaNoCoro() throws IOException {
        var r = run(fill(lot(), "A-0001", "S", ""), Corrections.empty());

        assertThat(r.ok()).isTrue();
        assertThat(r.corrections().corrections()).containsExactly(new TextCorrection(601, 2, 1, "zumboLaria",
                "zumbo Laria", 1, "PALAVRA_COLADA", "2026-12-22-01"));
        assertThat(r.incorporated()).hasSize(1);
    }

    @Test
    void correcaoPropriaAceitoFormaAntigaETituloMantido() throws IOException {
        String md = lot();
        md = fill(md, "A-0002", "S", "");
        md = fill(md, "A-0003", "C", "troli");
        md = fill(md, "A-0004", "F", "");
        var r = run(md, Corrections.empty());

        assertThat(r.errors()).isEmpty();
        assertThat(r.corrections().titles()).hasSize(1);
        TitleCorrection t = r.corrections().titles().get(0);
        assertThat(t.hymn()).isEqualTo(602);
        assertThat(t.from()).isEqualTo(t.to());
        assertThat(r.corrections().corrections()).extracting(TextCorrection::to).containsExactly("troli");
        assertThat(r.newOldForms()).containsExactly("tolim");
    }

    @Test
    void aceitoComoEstaViraAceitoENaoMudaNada() throws IOException {
        var r = run(fill(lot(), "A-0003", "A", ""), Corrections.empty());
        assertThat(r.corrections().accepted()).containsExactly(
                new Accepted(602, 1, 2, "ORTOGRAFIA", "trolim", "2026-12-22-01"));
        assertThat(r.corrections().corrections()).isEmpty();
    }

    @Test
    void tituloComCorrecaoPropria() throws IOException {
        var r = run(fill(lot(), "A-0002", "C", "Guia-me Pelo Caminho"), Corrections.empty());
        assertThat(r.corrections().titles()).extracting(TitleCorrection::to).containsExactly("Guia-me Pelo Caminho");
    }

    @Test
    void vazioPulaESemDecisoesNadaMuda() throws IOException {
        var r = run(lot(), Corrections.empty());
        assertThat(r.ok()).isTrue();
        assertThat(r.incorporated()).isEmpty();
        assertThat(r.corrections().isEmpty()).isTrue();
    }

    @Test
    void errosDePreenchimentoListamOIdENaoGravamNada() throws IOException {
        String md = lot();
        md = fill(md, "A-0001", "X", "");
        md = fill(md, "A-0003", "C", "");
        md = fill(md, "A-0004", "C", "alfa tolim");
        var r = run(md, Corrections.empty());

        assertThat(r.ok()).isFalse();
        assertThat(r.errors()).hasSize(3);
        assertThat(r.errors().get(0)).startsWith("A-0001").contains("desconhecido");
        assertThat(r.errors().get(1)).startsWith("A-0003").contains("sem texto");
        assertThat(r.errors().get(2)).startsWith("A-0004").contains("igual ao trecho");
    }

    @Test
    void formaAntigaSoParaOrtografiaESemSugestaoNaoAceitaS() throws IOException {
        String md = fill(lot(), "A-0001", "F", "");
        md = fill(md, "A-0003", "S", "");
        var r = run(md, Corrections.empty());
        assertThat(r.errors()).hasSize(2);
        assertThat(r.errors().get(0)).contains("A-0001").contains("ortografia");
        assertThat(r.errors().get(1)).contains("A-0003").contains("não tem sugestão");
    }

    @Test
    void decisaoDeAchadoQueNaoExisteMaisEObsoleta() throws IOException {
        // o lote foi escrito com o hino 601 sem a correção; agora a correção já existe: o achado sumiu
        String md = fill(lot(), "A-0001", "S", "");
        var corrected = new Corrections(List.of(), List.of(
                new TextCorrection(601, 2, 1, "zumboLaria", "zumbo Laria", 1, null, null)), List.of());
        var currentFindings = new ArrayList<>(findings());
        currentFindings.removeIf(f -> f.hymn() == 601);

        var r = DecisionIncorporator.incorporate(LotParser.parse(md), currentFindings, corrected, "L");

        assertThat(r.ok()).isTrue();
        assertThat(r.obsolete()).hasSize(1);
        assertThat(r.obsolete().get(0)).startsWith("A-0001").contains("hino 601");
        assertThat(r.corrections().corrections()).hasSize(1);
        assertThat(r.incorporated()).isEmpty();
    }

    @Test
    void correcaoLongaGeraAvisoMasGrava() throws IOException {
        String longText = "x".repeat(41);
        var r = run(fill(lot(), "A-0003", "C", longText), Corrections.empty());
        assertThat(r.ok()).isTrue();
        assertThat(r.warnings()).hasSize(1);
        assertThat(r.corrections().corrections()).hasSize(1);
    }

    @Test
    void commitGravaOsDoisArquivosEOrdemEstavel(@TempDir Path dir) throws IOException {
        Path corrections = dir.resolve("correcoes.json");
        Path forms = dir.resolve("formas-antigas.txt");
        CorrectionsFile.write(corrections, Corrections.empty());
        Files.writeString(forms, "# base\nvossa\n", StandardCharsets.UTF_8);
        String md = fill(lot(), "A-0001", "S", "");
        md = fill(md, "A-0004", "F", "");

        var r = run(md, CorrectionsFile.read(corrections));
        DecisionIncorporator.commit(r, corrections, forms);

        assertThat(CorrectionsFile.read(corrections).corrections()).hasSize(1);
        assertThat(Files.readString(forms, StandardCharsets.UTF_8))
                .startsWith("# base\nvossa\n").endsWith("# acrescentadas na revisão\ntolim\n");
        assertThat(Files.exists(dir.resolve("correcoes.json.tmp"))).isFalse();
        assertThat(Files.exists(dir.resolve("formas-antigas.txt.tmp"))).isFalse();
    }

    @Test
    void commitComErrosNaoGravaNada(@TempDir Path dir) throws IOException {
        Path corrections = dir.resolve("correcoes.json");
        Path forms = dir.resolve("formas-antigas.txt");
        CorrectionsFile.write(corrections, Corrections.empty());
        Files.writeString(forms, "vossa\n", StandardCharsets.UTF_8);
        String before = Files.readString(corrections, StandardCharsets.UTF_8);

        var r = run(fill(lot(), "A-0001", "X", ""), Corrections.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> DecisionIncorporator.commit(r, corrections, forms))
                .isInstanceOf(IllegalStateException.class);
        assertThat(Files.readString(corrections, StandardCharsets.UTF_8)).isEqualTo(before);
        assertThat(Files.readString(forms, StandardCharsets.UTF_8)).isEqualTo("vossa\n");
    }

    @Test
    void ordemDoArquivoFicaEstavelMesmoComDecisoesFora(@TempDir Path dir) throws IOException {
        var existing = new Corrections(List.of(), List.of(
                new TextCorrection(600, 1, 1, "aa", "bb", 1, null, "antigo"),
                new TextCorrection(100, 1, 1, "cc", "dd", 1, null, "antigo")), List.of());
        var r = run(fill(lot(), "A-0001", "S", ""), existing);
        Path file = dir.resolve("c.json");
        CorrectionsFile.write(file, r.corrections());
        var back = CorrectionsFile.read(file).corrections();
        assertThat(back).extracting(TextCorrection::hymn).containsExactly(100, 600, 601);
    }
}
