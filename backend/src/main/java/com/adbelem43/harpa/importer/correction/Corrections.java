package com.adbelem43.harpa.importer.correction;

import java.util.List;

/**
 * Modelo do {@code data/correcoes.json}: títulos finais, correções de trecho e achados aceitos como estão.
 * A posição de um trecho é (hino, bloco na ordem da fonte antes da expansão do coro, linha), ambos de 1.
 */
public record Corrections(List<TitleCorrection> titles, List<TextCorrection> corrections,
                          List<Accepted> accepted) {

    public static final int VERSION = 1;

    /** Título final de um hino; {@code from} é o título como o TitleFormatter o deixa. */
    public record TitleCorrection(int hymn, String from, String to, String reason, String batch) {
    }

    /** Troca a {@code occurrence}-ésima ocorrência de {@code from} na linha por {@code to}. */
    public record TextCorrection(int hymn, int block, int line, String from, String to, int occurrence,
                                 String reason, String batch) {
    }

    /** Achado aceito como está: só tira da lista de revisão, não muda a importação. */
    public record Accepted(int hymn, int block, int line, String category, String excerpt, String batch) {
    }

    public Corrections {
        titles = List.copyOf(titles);
        corrections = List.copyOf(corrections);
        accepted = List.copyOf(accepted);
    }

    public static Corrections empty() {
        return new Corrections(List.of(), List.of(), List.of());
    }

    public boolean isEmpty() {
        return titles.isEmpty() && corrections.isEmpty() && accepted.isEmpty();
    }

    /** Só as correções (títulos e trechos) de um hino, na ordem do arquivo. */
    public Corrections forHymn(int number) {
        return new Corrections(
                titles.stream().filter(t -> t.hymn() == number).toList(),
                corrections.stream().filter(c -> c.hymn() == number).toList(),
                accepted.stream().filter(a -> a.hymn() == number).toList());
    }
}
