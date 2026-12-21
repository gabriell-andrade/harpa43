package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HymnImportServiceDifferencesTests {

    private static Hymn hymn(String title, List<String>... verses) {
        return new Hymn(9001, title, java.util.Arrays.stream(verses)
                .map(lines -> new HymnBlock(BlockType.VERSE, lines)).toList());
    }

    @Test
    @SuppressWarnings("unchecked")
    void diferencaDeLinhaSaiSoEmTrecho() {
        String before = "alfa beta zumboLaria gama delta epsilon";
        String after = "alfa beta zumbo Laria gama delta epsilon";
        List<String> diffs = HymnImportService.describeDifferences(
                hymn("Titulo", List.of("uma linha", before)), hymn("Titulo", List.of("uma linha", after)));
        assertThat(diffs).containsExactly("bloco 1, linha 2: «beta zumboLaria gama» → «beta zumbo Laria»");
        assertThat(String.join("\n", diffs)).doesNotContain(before).doesNotContain(after);
    }

    @Test
    @SuppressWarnings("unchecked")
    void tituloContinuaInteiroEQuantidadeDeLinhasSoContagem() {
        List<String> diffs = HymnImportService.describeDifferences(
                hymn("Titulo A", List.of("um dois tres", "quatro cinco seis")),
                hymn("Titulo B", List.of("um dois tres")));
        assertThat(diffs).contains("título: \"Titulo A\" -> \"Titulo B\"");
        assertThat(diffs).contains("bloco 1: 2 linhas -> 1 linhas");
        assertThat(String.join("\n", diffs)).doesNotContain("quatro cinco seis");
    }
}
