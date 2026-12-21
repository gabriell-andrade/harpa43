package com.adbelem43.harpa.importer;

import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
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
        List<NormalizedHymn> normalized,
        CorrectionsInfo correctionsInfo,
        List<CorrectionOutcome> unmatchedCorrections) {

    public record UpdatedHymn(int number, List<String> differences) {
    }

    public record IgnoredHymn(Integer number, String reason) {
    }

    /**
     * Arquivo de correções usado: {@code file} nulo = nenhum configurado; {@code found} falso = configurado mas
     * ausente (importa sem correções e avisa).
     */
    public record CorrectionsInfo(String file, boolean found) {
        public static CorrectionsInfo none() {
            return new CorrectionsInfo(null, false);
        }
    }

    /** Sem informação de correções (importação sem o arquivo configurado). */
    public ImportReport(OffsetDateTime generatedAt, String file, long fileSizeBytes, String fileSha256,
                        boolean success, String failureReason, int read, int valid, List<Integer> created,
                        List<UpdatedHymn> updated, int unchanged, List<IgnoredHymn> ignored,
                        List<Integer> missingFromSource, List<Integer> keptOutsideSource, long totalHymns,
                        long totalBlocks, List<NormalizedHymn> normalized) {
        this(generatedAt, file, fileSizeBytes, fileSha256, success, failureReason, read, valid, created, updated,
                unchanged, ignored, missingFromSource, keptOutsideSource, totalHymns, totalBlocks, normalized,
                CorrectionsInfo.none(), List.of());
    }

    public static ImportReport failure(OffsetDateTime at, String file, long size, String sha256, String reason,
                                       int read, List<IgnoredHymn> ignored) {
        return new ImportReport(at, file, size, sha256, false, reason, read, 0, List.of(), List.of(), 0,
                ignored, List.of(), List.of(), 0, 0, List.of());
    }

    /** Houve hinos novos ou atualizados (só então o relatório fixo é substituído). */
    public boolean hadChanges() {
        return success && (!created.isEmpty() || !updated.isEmpty());
    }
}
