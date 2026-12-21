package com.adbelem43.harpa.importer;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parâmetros do importador: {@code harpa.import.file} (JSON da fonte), {@code harpa.import.report} (.md fixo, o
 * último relatório com mudança), {@code harpa.import.corrections} (correcoes.json, opcional) e
 * {@code harpa.import.report-dir} (pasta-base do histórico; o histórico vai em {@code <dir>/importacao};
 * opcional: sem ela, só o relatório fixo é gravado, sempre).
 */
@ConfigurationProperties("harpa.import")
public record ImportProperties(String file, String report, String corrections, String reportDir) {
}
