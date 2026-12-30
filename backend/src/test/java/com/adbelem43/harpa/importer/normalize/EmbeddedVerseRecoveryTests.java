package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EmbeddedVerseRecoveryTests {

    private static SourceGroup v(int n, String... lines) {
        return new SourceGroup(SourceGroupKind.VERSE, n, List.of(lines));
    }

    private static SourceGroup c(String... lines) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, List.of(lines));
    }

    @Test
    void separaEstrofeQueEstavaNoCoro() {
        var r = EmbeddedVerseRecovery.recover(
                List.of(v(1, "um"), c("coro a", "coro b", "2 dois a", "dois b"), v(3, "tres")));

        assertThat(r.groups()).containsExactly(v(1, "um"), c("coro a", "coro b"), v(2, "dois a", "dois b"),
                v(3, "tres"));
        assertThat(r.recovered()).containsExactly(2);
        assertThat(r.irregularNumbering()).isFalse();
    }

    @Test
    void separaEstrofeQueEstavaEmOutraEstrofe() {
        var r = EmbeddedVerseRecovery.recover(List.of(v(1, "um", "2 dois"), v(3, "tres")));

        assertThat(r.groups()).containsExactly(v(1, "um"), v(2, "dois"), v(3, "tres"));
    }

    @Test
    void semFalhaDeNumeracaoNadaMuda() {
        var input = List.of(v(1, "um", "2 vezes cantarei"), v(2, "dois"));

        var r = EmbeddedVerseRecovery.recover(input);

        assertThat(r.groups()).isEqualTo(input);
        assertThat(r.recovered()).isEmpty();
        assertThat(r.irregularNumbering()).isFalse();
    }

    @Test
    void duasLinhasCandidatasNaoSeparam() {
        var input = List.of(v(1, "um", "2 dois"), c("coro", "2 outra"), v(3, "tres"));

        var r = EmbeddedVerseRecovery.recover(input);

        assertThat(r.groups()).isEqualTo(input);
        assertThat(r.irregularNumbering()).isTrue();
    }

    @Test
    void nenhumaLinhaOuPrimeiraLinhaDoBlocoNaoSepara() {
        var semLinha = List.of(v(1, "um"), v(3, "tres"));
        var naPrimeira = List.of(v(1, "um"), c("2 dois", "resto"), v(3, "tres"));

        assertThat(EmbeddedVerseRecovery.recover(semLinha).groups()).isEqualTo(semLinha);
        assertThat(EmbeddedVerseRecovery.recover(semLinha).irregularNumbering()).isTrue();
        assertThat(EmbeddedVerseRecovery.recover(naPrimeira).groups()).isEqualTo(naPrimeira);
    }
}
