package com.adbelem43.harpa.importer.normalize;

public record Rejection(Integer number, String reason) implements NormalizationResult {
}
