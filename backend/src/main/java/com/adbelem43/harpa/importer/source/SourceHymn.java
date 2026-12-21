package com.adbelem43.harpa.importer.source;

import java.util.List;

/**
 * Hino como lido da fonte, sem nenhuma limpeza. {@code problems} guarda falhas de leitura
 * daquele registro (ex.: tipo desconhecido), que o validador transforma em "ignorado".
 */
public record SourceHymn(Integer number, String title, List<SourceGroup> groups, List<String> problems) {

    public SourceHymn {
        groups = groups == null ? List.of() : List.copyOf(groups);
        problems = problems == null ? List.of() : List.copyOf(problems);
    }
}
