package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.normalize.NormalizedHymn;

import java.time.OffsetDateTime;
import java.util.List;

/** Resultado de uma execução do importador (sucesso ou falha), base do relatório em Markdown. */
public record ImportReport(
        OffsetDateTime generatedAt,
        String file,
        long fileSizeBytes,
        String fileSha256,
        boolean success,
        String failureReason,
        int read,
        int valid,
        List<Integer> created,
        List<UpdatedHymn> updated,
        int unchanged,
        List<IgnoredHymn> ignored,
        List<Integer> missingFromSource,
        List<Integer> keptOutsideSource,
        long totalHymns,
        long totalBlocks,
        List<NormalizedHymn> normalized) {

    public record UpdatedHymn(int number, List<String> differences) {
    }

    public record IgnoredHymn(Integer number, String reason) {
    }

    public static ImportReport failure(OffsetDateTime at, String file, long size, String sha256, String reason,
                                       int read, List<IgnoredHymn> ignored) {
        return new ImportReport(at, file, size, sha256, false, reason, read, 0, List.of(), List.of(), 0,
                ignored, List.of(), List.of(), 0, 0, List.of());
    }
}
