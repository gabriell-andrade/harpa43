package com.adbelem43.harpa.importer;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Parâmetros do importador: {@code harpa.import.file} (JSON da fonte) e {@code harpa.import.report} (.md). */
@ConfigurationProperties("harpa.import")
public record ImportProperties(String file, String report) {
}
