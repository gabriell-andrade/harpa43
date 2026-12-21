package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.normalize.HymnNormalizer;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.review.spelling.HunspellDictionary;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import com.adbelem43.harpa.importer.review.spelling.SpellingChecker;
import com.adbelem43.harpa.importer.source.SourceGroup;
import com.adbelem43.harpa.importer.source.SourceGroupKind;
import com.adbelem43.harpa.importer.source.SourceHymn;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/** Dados fictícios para os testes da revisão (nenhuma letra real). Dicionário de teste: alfa beta zumbo laria. */
final class ReviewFixtures {

    private static final Path DICT = Paths.get("src", "test", "resources", "importer", "dicionario-teste");

    private ReviewFixtures() {
    }

    static SourceGroup v(Integer label, String... lines) {
        return new SourceGroup(SourceGroupKind.VERSE, label, List.of(lines));
    }

    static SourceGroup c(String... lines) {
        return new SourceGroup(SourceGroupKind.CHORUS, null, List.of(lines));
    }

    static SourceHymn source(int number, String title, SourceGroup... groups) {
        return new SourceHymn(number, title, List.of(groups), List.of());
    }

    static NormalizedHymn normalize(SourceHymn source, Corrections corrections) {
        return (NormalizedHymn) HymnNormalizer.normalize(source, corrections);
    }

    static NormalizedHymn normalize(SourceHymn source) {
        return normalize(source, Corrections.empty());
    }

    static SpellingChecker checker(OldForms forms) throws IOException {
        return new SpellingChecker(HunspellDictionary.load(DICT.resolve("teste.aff"), DICT.resolve("teste.dic")),
                forms);
    }

    /** Estrutura do hino 7: v c v v v, o coro tem 4 cópias na tela; erro de coro numa palavra colada. */
    static SourceHymn hymnWithChorusError(int number) {
        return source(number, "TITULO FICTICIO", v(1, "alfa beta alfa"), c("beta zumboLaria alfa", "alfa beta alfa"),
                v(2, "beta alfa beta"), v(3, "alfa alfa beta"), v(4, "beta beta alfa"));
    }
}
