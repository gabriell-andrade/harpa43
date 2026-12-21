package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SuspectDetectorTests {

    private static List<SuspectRule> rules(String... lines) {
        var group = new SourceGroup(SourceGroupKind.VERSE, 1, List.of(lines));
        return SuspectDetector.detect(7, List.of(group)).stream().map(Suspect::rule).toList();
    }

    @Test
    void linhaLimpaSemAchado() {
        assertThat(rules("Louvai ao Senhor, aleluia!", "Cantai a Deus com alegria")).isEmpty();
    }

    @Test
    void letraSolta() {
        assertThat(rules("louvai p ra o Rei")).containsExactly(SuspectRule.LETRA_SOLTA);
        assertThat(rules("louvai a Deus e o Rei")).isEmpty();
    }

    @Test
    void pontuacaoNoInicio() {
        assertThat(rules(", louvai ao Rei")).containsExactly(SuspectRule.PONTUACAO_NO_INICIO);
    }

    @Test
    void exclamacaoNaPalavra() {
        assertThat(rules("louvai!ao Rei")).containsExactly(SuspectRule.EXCLAMACAO_NA_PALAVRA);
    }

    @Test
    void aspasDesbalanceadasNoBloco() {
        assertThat(rules("Disse: \"vem", "louvai ao Rei")).containsExactly(SuspectRule.ASPAS_DESBALANCEADAS);
        assertThat(rules("Disse: \u201Cvem")).containsExactly(SuspectRule.ASPAS_DESBALANCEADAS);
    }

    @Test
    void aspasAbrindoNumaLinhaEFechandoNaSeguinteNaoAcusa() {
        assertThat(rules("Disse: \"vem", "louvai ao Rei\"")).isEmpty();
    }

    @Test
    void palavraColada() {
        assertThat(rules("louvai ao fimE depois")).containsExactly(SuspectRule.PALAVRA_COLADA);
    }

    @Test
    void caractereEstranho() {
        assertThat(rules("louvai 3 vezes")).containsExactly(SuspectRule.CARACTERE_ESTRANHO);
        assertThat(rules("louvai ao Rei <")).containsExactly(SuspectRule.CARACTERE_ESTRANHO);
        assertThat(rules("louvai ao Rei \uFFFD")).containsExactly(SuspectRule.CARACTERE_ESTRANHO);
    }

    @Test
    void possivelAutoriaForaDoFim() {
        assertThat(rules("A.B.C.", "louvai ao Rei")).containsExactly(SuspectRule.POSSIVEL_AUTORIA);
    }

    @Test
    void estrofeSemNumero() {
        var group = new SourceGroup(SourceGroupKind.VERSE, null, List.of("louvai ao Rei"));
        assertThat(SuspectDetector.detect(7, List.of(group))).extracting(Suspect::rule)
                .containsExactly(SuspectRule.ESTROFE_SEM_NUMERO);
    }

    @Test
    void blocoDe12LinhasNaoAcusaE13Acusa() {
        assertThat(rules(block(12))).isEmpty();
        assertThat(rules(block(13))).containsExactly(SuspectRule.BLOCO_LONGO);
    }

    @Test
    void posicaoDoAchado() {
        var group = new SourceGroup(SourceGroupKind.CHORUS, null, List.of("louvai ao Rei", "p ra Deus"));
        var s = SuspectDetector.detect(32, List.of(new SourceGroup(SourceGroupKind.VERSE, 1, List.of("ok")), group))
                .get(0);
        assertThat(s.number()).isEqualTo(32);
        assertThat(s.groupIndex()).isEqualTo(1);
        assertThat(s.lineIndex()).isEqualTo(1);
        assertThat(s.kind()).isEqualTo(SourceGroupKind.CHORUS);
        assertThat(s.line()).isEqualTo("p ra Deus");
    }

    private static String marked(String line, SuspectRule rule) {
        var group = new SourceGroup(SourceGroupKind.VERSE, 1, List.of(line));
        Suspect s = SuspectDetector.detect(7, List.of(group)).stream().filter(x -> x.rule() == rule).findFirst()
                .orElseThrow();
        return line.substring(s.start(), s.end());
    }

    @Test
    void posicaoDoProblemaNaLinha() {
        assertThat(marked("louvai p ra o Rei", SuspectRule.LETRA_SOLTA)).isEqualTo("p");
        assertThat(marked("p louvai ao Rei", SuspectRule.LETRA_SOLTA)).isEqualTo("p");
        assertThat(marked("louvai ao Rei x", SuspectRule.LETRA_SOLTA)).isEqualTo("x");
        assertThat(marked(", louvai ao Rei", SuspectRule.PONTUACAO_NO_INICIO)).isEqualTo(",");
        assertThat(marked("louvai!ao Rei", SuspectRule.EXCLAMACAO_NA_PALAVRA)).isEqualTo("i!a");
        assertThat(marked("louvai ao fimE depois", SuspectRule.PALAVRA_COLADA)).isEqualTo("mE");
        assertThat(marked("louvai 3 vezes", SuspectRule.CARACTERE_ESTRANHO)).isEqualTo("3");
        assertThat(marked("Disse: \"vem", SuspectRule.ASPAS_DESBALANCEADAS)).isEqualTo("\"");
        assertThat(marked("A.B.C.", SuspectRule.POSSIVEL_AUTORIA)).isEqualTo("A.B.C.");
    }

    @Test
    void posicaoDeBlocoLongoESemNumeroEhAPrimeiraPalavra() {
        var long13 = new SourceGroup(SourceGroupKind.VERSE, 1, List.of(block(13)));
        var s = SuspectDetector.detect(7, List.of(long13)).get(0);
        assertThat(s.rule()).isEqualTo(SuspectRule.BLOCO_LONGO);
        assertThat(s.line().substring(s.start(), s.end())).isEqualTo("louvai");
        var unnumbered = new SourceGroup(SourceGroupKind.VERSE, null, List.of("louvai ao Rei"));
        var u = SuspectDetector.detect(7, List.of(unnumbered)).get(0);
        assertThat(u.line().substring(u.start(), u.end())).isEqualTo("louvai");
    }

    private static String[] block(int n) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            lines.add("louvai ao Rei");
        }
        return lines.toArray(new String[0]);
    }
}
