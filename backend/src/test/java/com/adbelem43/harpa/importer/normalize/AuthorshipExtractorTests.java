package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.normalize.AuthorshipExtractor.AuthorshipKind;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorshipExtractorTests {

    private static SourceGroup verse(Integer label, String... lines) {
        return new SourceGroup(SourceGroupKind.VERSE, label, List.of(lines));
    }

    private static SourceGroup chorus(String... lines) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, List.of(lines));
    }

    private static AuthorshipExtractor.AuthorshipResult run(SourceGroup... groups) {
        return AuthorshipExtractor.extract(List.of(groups));
    }

    @Test
    void iniciaisEmLinhaPropria() {
        var r = run(verse(1, "Louvai ao Rei", "H.M.W."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(r.author()).contains("H.M.W.");
        assertThat(r.groups().get(0).lines()).containsExactly("Louvai ao Rei");
    }

    @Test
    void iniciaisSemPontoFinal() {
        var r = run(verse(1, "Louvai ao Rei", "A.B.C"));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(r.groups().get(0).lines()).containsExactly("Louvai ao Rei");
    }

    @Test
    void iniciaisComPontuacaoSolta() {
        var r = run(verse(1, "Louvai ao Rei", "A.B.C. ."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(r.groups().get(0).lines()).containsExactly("Louvai ao Rei");
    }

    @Test
    void iniciaisComBarra() {
        var r = run(verse(1, "Louvai ao Rei", "A.B.C/D.E"));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(r.author()).contains("A.B.C/D.E");
    }

    @Test
    void iniciaisComNomeAbreviadoDeDuasMinusculas() {
        var r = run(verse(1, "Louvai ao Rei", "J.Ab."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_LINE);
    }

    @Test
    void duasLinhasDeAutoria() {
        var r = run(verse(1, "Louvai ao Rei", "E.J. e", "F.S."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(r.author()).contains("E.J. e F.S.");
        assertThat(r.groups().get(0).lines()).containsExactly("Louvai ao Rei");
    }

    @Test
    void autorComDoisPontos() {
        var r = run(verse(1, "Louvai ao Rei", "Autor: Fulano de Tal"));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_LINE);
        assertThat(r.groups().get(0).lines()).containsExactly("Louvai ao Rei");
    }

    @Test
    void grupoSemNumeroSoComAutoriaSome() {
        var r = run(verse(1, "Louvai ao Rei"), chorus("Aleluia"), verse(null, "A.B."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.OWN_GROUP);
        assertThat(r.groups()).hasSize(2);
        assertThat(r.author()).contains("A.B.");
    }

    @Test
    void autoriaColadaNoFimDaLetra() {
        var r = run(verse(1, "Cantai a Deus", "Louvai ao Rei! J.Ab."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.GLUED);
        assertThat(r.author()).contains("J.Ab.");
        assertThat(r.groups().get(0).lines()).containsExactly("Cantai a Deus", "Louvai ao Rei!");
    }

    @Test
    void autoriaColadaSoUmaInicial() {
        var r = run(verse(1, "Cantai a Deus", "Raiou um novo dia. A."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.GLUED);
        assertThat(r.groups().get(0).lines()).containsExactly("Cantai a Deus", "Raiou um novo dia.");
    }

    @Test
    void autoriaColadaNoCoroFinal() {
        var r = run(verse(1, "Cantai a Deus"), chorus("Aleluia ao Rei! M.A."));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.GLUED);
        assertThat(r.groups().get(1).lines()).containsExactly("Aleluia ao Rei!");
    }

    @Test
    void iniciaisColadasNaPenultimaLinhaDoUltimoGrupo() {
        var r = run(verse(1, "Cantai a Deus"), verse(2, "Louvai ao Rei! A.B.C.", "Cantai sempre"));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.GLUED);
        assertThat(r.author()).contains("A.B.C.");
        assertThat(r.groups().get(1).lines()).containsExactly("Louvai ao Rei!", "Cantai sempre");
    }

    @Test
    void penultimaComUmaSoInicialOuAntesDelaNaoMuda() {
        assertThat(run(verse(1, "Raiou o dia. A.", "Cantai")).kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(run(verse(1, "Louvai! A.B.", "Cantai", "Sempre")).kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(run(verse(1, "Louvai! A.B."), verse(2, "Cantai", "Sempre")).kind())
                .isEqualTo(AuthorshipKind.NONE);
    }

    @Test
    void autorDentroDaLetraNaoEhAutoria() {
        var r = run(verse(1, "O Autor da vida", "venceu a morte"));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(r.groups().get(0).lines()).containsExactly("O Autor da vida", "venceu a morte");
        assertThat(run(verse(1, "Cantai", "O Autor da vida")).kind()).isEqualTo(AuthorshipKind.NONE);
    }

    @Test
    void interjeicaoOENaoEhIniciais() {
        assertThat(run(verse(1, "Cantai a Deus", "Ó.")).kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(run(verse(1, "Cantai a Deus", "Oh.")).kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(run(verse(1, "Cantai a Deus!", "Sim.")).kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(run(verse(1, "Cantai a Deus. Paz.")).kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(run(verse(1, "Cantai a Deus. Ó.")).kind()).isEqualTo(AuthorshipKind.NONE);
    }

    @Test
    void iniciaisNoMeioDoHinoFicam() {
        var r = run(verse(1, "Cantai a Deus", "A.B.C.", "Louvai ao Rei"));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(r.groups().get(0).lines()).containsExactly("Cantai a Deus", "A.B.C.", "Louvai ao Rei");
    }

    @Test
    void ultimaLinhaNormalSemIniciais() {
        var r = run(verse(1, "Cantai a Deus", "Louvai ao Rei, aleluia!"));
        assertThat(r.kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(r.author()).isEmpty();
    }

    @Test
    void listaVaziaOuGrupoVazio() {
        assertThat(AuthorshipExtractor.extract(List.of()).kind()).isEqualTo(AuthorshipKind.NONE);
        assertThat(run(verse(1)).kind()).isEqualTo(AuthorshipKind.NONE);
    }
}
