package com.adbelem43.harpa.importer.normalize;

/** Resultado da normalização de um hino: normalizado ou rejeitado (com motivo). */
public sealed interface NormalizationResult permits NormalizedHymn, Rejection {
}
