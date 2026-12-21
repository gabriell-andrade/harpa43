package com.adbelem43.harpa.importer.normalize;

import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HymnValidatorTests {

    private static final List<SourceGroup> OK =
            List.of(new SourceGroup(SourceGroupKind.VERSE, 1, List.of("linha")));

    @Test
    void valido() {
        assertThat(HymnValidator.validate(7, "Titulo", OK, List.of())).isEmpty();
        assertThat(HymnValidator.validate(1, "Titulo", OK, List.of())).isEmpty();
        assertThat(HymnValidator.validate(640, "Titulo", OK, List.of())).isEmpty();
    }

    @Test
    void numeroInvalido() {
        for (Integer n : new Integer[]{0, 641, null, -1}) {
            assertThat(HymnValidator.validate(n, "Titulo", OK, List.of()))
                    .hasValueSatisfying(m -> assertThat(m).startsWith("número inválido"));
        }
    }

    @Test
    void semTitulo() {
        assertThat(HymnValidator.validate(7, "   ", OK, List.of())).contains("sem título");
        assertThat(HymnValidator.validate(7, null, OK, List.of())).contains("sem título");
    }

    @Test
    void soCoroOuSemBlocosOuBlocosVazios() {
        var chorusOnly = List.of(new SourceGroup(SourceGroupKind.CHORUS, null, List.of("linha")));
        var emptyVerse = List.of(new SourceGroup(SourceGroupKind.VERSE, 1, List.of()));
        assertThat(HymnValidator.validate(7, "T", chorusOnly, List.of())).contains("sem nenhuma estrofe");
        assertThat(HymnValidator.validate(7, "T", emptyVerse, List.of())).contains("sem nenhuma estrofe");
        assertThat(HymnValidator.validate(7, "T", List.of(), List.of())).contains("sem nenhuma estrofe");
    }

    @Test
    void problemaDeLeitura() {
        assertThat(HymnValidator.validate(7, "T", OK, List.of("tipo desconhecido: x")))
                .hasValueSatisfying(m -> assertThat(m).contains("tipo desconhecido: x"));
    }
}
