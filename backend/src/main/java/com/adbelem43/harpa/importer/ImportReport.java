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
        List<Integer> updated,
        int unchanged,
        List<IgnoredHymn> ignored,
        List<IgnoredHymn> removed,
        List<StructureComparison.Change> structureChanges,
        long totalHymns,
        long totalBlocks,
        List<NormalizedHymn> normalized) {

    /** Hino ignorado na leitura ou removido do banco: só o número e o motivo. */
    public record IgnoredHymn(Integer number, String reason) {
    }

    public boolean changedDatabase() {
        return success && !(created.isEmpty() && updated.isEmpty() && removed.isEmpty());
    }

    public static ImportReport failure(OffsetDateTime at, String file, long size, String sha256, String reason,
                                       int read, List<IgnoredHymn> ignored) {
        return new ImportReport(at, file, size, sha256, false, reason, read, 0, List.of(), List.of(), 0,
                ignored, List.of(), List.of(), 0, 0, List.of());
    }
}
