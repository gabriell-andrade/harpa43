package com.adbelem43.harpa.importer;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parâmetros do importador, todos obrigatórios: {@code harpa.import.file} (JSON da fonte),
 * {@code harpa.import.report} (.md) e {@code harpa.import.baseline} (CSV com a estrutura da fonte anterior).
 */
@ConfigurationProperties("harpa.import")
public record ImportProperties(String file, String report, String baseline) {
}
