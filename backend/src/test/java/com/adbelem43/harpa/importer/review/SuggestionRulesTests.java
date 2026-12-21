package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.review.SuggestionRules.Edit;
import com.adbelem43.harpa.importer.review.SuggestionRules.Suggestion;
import com.adbelem43.harpa.importer.text.Excerpt;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SuggestionRulesTests {

    private static Suggestion suggest(Category category, List<String> block, int lineIndex, String problem) {
        String line = block.get(lineIndex);
        int start = line.indexOf(problem);
        Excerpt ex = Excerpt.of(line, start, start + problem.length());
        return SuggestionRules.suggest(category, block, lineIndex, ex, start - ex.start(),
                start + problem.length() - ex.start());
    }

    @Test
    void letraSoltaJuntaComApostrofoReto() {
        var s = suggest(Category.LETRA_SOLTA, List.of("louvai p ra o Rei"), 0, "p");
        assertThat(s.text()).isEqualTo("louvai p'ra");
        assertThat(s.extra()).isEmpty();
    }

    @Test
    void letraSoltaNoFimDaLinhaVaiParaRevisar() {
        assertThat(suggest(Category.LETRA_SOLTA, List.of("alfa beta gama x"), 0, "x")).isNull();
    }

    @Test
    void palavraColadaPoeEspacoEntreAMinusculaEAMaiuscula() {
        var s = suggest(Category.PALAVRA_COLADA, List.of("ola zumboLaria x"), 0, "oL");
        assertThat(s.text()).isEqualTo("zumbo Laria");
    }

    @Test
    void caractereEstranhoERemovidoSemDeixarEspacoDuplo() {
        var s = suggest(Category.CARACTERE_ESTRANHO, List.of("alfa beta gama 3 delta epsilon"), 0, "3");
        assertThat(s.text()).isEqualTo("gama delta");
    }

    @Test
    void caractereDeSubstituicaoVaiParaRevisar() {
        assertThat(suggest(Category.CARACTERE_ESTRANHO, List.of("alfa beta gama \uFFFD delta epsilon"), 0,
                "\uFFFD")).isNull();
    }

    @Test
    void pontuacaoNoInicioSobeParaOFimDaLinhaAnteriorQuandoElaNaoTemPontuacao() {
        var block = List.of("alfa beta gama", ", delta epsilon zeta");
        var s = suggest(Category.PONTUACAO_NO_INICIO, block, 1, ",");
        assertThat(s.text()).isEqualTo("delta");
        assertThat(s.extra()).containsExactly(new Edit(-1, "beta gama", "beta gama,", 1));
    }

    @Test
    void pontuacaoNoInicioSoRemoveQuandoALinhaAnteriorJaTemPontuacao() {
        var s = suggest(Category.PONTUACAO_NO_INICIO, List.of("alfa beta gama.", ", delta epsilon zeta"), 1, ",");
        assertThat(s.text()).isEqualTo("delta");
        assertThat(s.extra()).isEmpty();
    }

    @Test
    void pontuacaoNoInicioSemLinhaAnteriorVaiParaRevisar() {
        assertThat(suggest(Category.PONTUACAO_NO_INICIO, List.of(", delta epsilon zeta"), 0, ",")).isNull();
    }

    @Test
    void aspaUnicaNoBlocoERemovida() {
        var s = suggest(Category.ASPAS_DESBALANCEADAS, List.of("alfa \"beta gama delta"), 0, "\"");
        assertThat(s.text()).isEqualTo("alfa beta gama");
    }

    @Test
    void maisDeUmaAspaNoBlocoVaiParaRevisar() {
        assertThat(suggest(Category.ASPAS_DESBALANCEADAS,
                List.of("alfa \"beta gama delta", "alfa \u201Cbeta gama"), 0, "\"")).isNull();
    }

    @Test
    void categoriasSemSugestaoSegura() {
        assertThat(suggest(Category.EXCLAMACAO_NA_PALAVRA, List.of("alfa beta!gama delta"), 0, "a!g")).isNull();
        assertThat(suggest(Category.ORTOGRAFIA, List.of("alfa trolim beta gama"), 0, "trolim")).isNull();
        assertThat(suggest(Category.TITULO_DUVIDOSO, List.of("alfa beta gama"), 0, "beta")).isNull();
    }
}
