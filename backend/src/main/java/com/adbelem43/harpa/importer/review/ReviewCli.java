package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.CorrectionOutcome;
import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.CorrectionsFile;
import com.adbelem43.harpa.importer.correction.CorrectionsFileException;
import com.adbelem43.harpa.importer.normalize.HymnNormalizer;
import com.adbelem43.harpa.importer.normalize.NormalizedHymn;
import com.adbelem43.harpa.importer.report.ReportHistory;
import com.adbelem43.harpa.importer.review.LotParser.ParsedLot;
import com.adbelem43.harpa.importer.review.ReviewState.Row;
import com.adbelem43.harpa.importer.review.spelling.HunspellDictionary;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import com.adbelem43.harpa.importer.review.spelling.SpellingChecker;
import com.adbelem43.harpa.importer.source.AdoniasV3Reader;
import com.adbelem43.harpa.importer.source.SourceHymn;
import com.adbelem43.harpa.importer.source.SourceReadException;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Linha de comando da revisão das letras (DT-05): main sem Spring e sem banco, que roda o mesmo pipeline do
 * importador direto dos arquivos (fonte + correções), incorpora o lote preenchido e gera o próximo.
 *
 * <p>Argumentos ({@code --chave=valor}): {@code --fonte}, {@code --correcoes}, {@code --formas} e
 * {@code --dicionario} (pasta com pt_BR.aff e pt_BR.dic) são obrigatórios; {@code --trabalho} (padrão
 * {@code .dev}), {@code --hinos} (50), {@code --confianca} (alta, media, baixa ou todas), {@code --categoria} e
 * {@code --so-incorporar}. Saídas: 0 concluído; 1 falha (arquivo malformado, lote com erro, dicionário ausente);
 * 2 parâmetro obrigatório ausente.
 */
public final class ReviewCli {

    public static final int EXIT_OK = 0;
    public static final int EXIT_FAILURE = 1;
    public static final int EXIT_MISSING_PARAMETER = 2;

    private ReviewCli() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err, LocalDateTime.now()));
    }

    public static int run(String[] args, PrintStream out, PrintStream err, LocalDateTime now) {
        Map<String, String> params = parse(args);
        for (String required : List.of("fonte", "correcoes", "formas", "dicionario")) {
            if (isBlank(params.get(required))) {
                err.println("Parâmetro obrigatório ausente: --" + required + "=<caminho>");
                return EXIT_MISSING_PARAMETER;
            }
        }
        int hymnLimit = 50;
        Category categoryFilter = null;
        try {
            if (!isBlank(params.get("hinos"))) {
                hymnLimit = Integer.parseInt(params.get("hinos").strip());
            }
            if (!isBlank(params.get("categoria"))) {
                categoryFilter = Category.valueOf(params.get("categoria").strip().toUpperCase());
            }
        } catch (IllegalArgumentException e) {
            err.println("Parâmetro inválido: " + e.getMessage());
            return EXIT_MISSING_PARAMETER;
        }
        String confidence = isBlank(params.get("confianca")) ? null : params.get("confianca").strip();
        if (confidence != null && !confidence.equalsIgnoreCase("todas") && Confidence.parse(confidence) == null) {
            err.println("Parâmetro inválido: --confianca deve ser alta, media, baixa ou todas");
            return EXIT_MISSING_PARAMETER;
        }
        try {
            return new Run(Path.of(params.get("fonte")), Path.of(params.get("correcoes")),
                    Path.of(params.get("formas")), Path.of(params.get("dicionario")),
                    Path.of(isBlank(params.get("trabalho")) ? ".dev" : params.get("trabalho")), hymnLimit,
                    confidence, categoryFilter, params.containsKey("so-incorporar"), out, err, now).execute();
        } catch (CorrectionsFileException | SourceReadException | IOException e) {
            err.println("Falhou: " + e.getMessage());
            return EXIT_FAILURE;
        }
    }

    private static Map<String, String> parse(String[] args) {
        Map<String, String> out = new HashMap<>();
        for (String arg : args) {
            if (!arg.startsWith("--")) {
                continue;
            }
            int eq = arg.indexOf('=');
            if (eq < 0) {
                out.put(arg.substring(2), "true");
            } else {
                out.put(arg.substring(2, eq), arg.substring(eq + 1));
            }
        }
        return out;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Uma execução, com os caminhos já resolvidos. */
    private record Run(Path source, Path correctionsFile, Path oldFormsFile, Path dictionaryDir, Path work,
                       int hymnLimit, String confidence, Category category, boolean onlyIncorporate,
                       PrintStream out, PrintStream err, LocalDateTime now) {

        int execute() throws IOException {
            Path reviewDir = work.resolve("revisao");
            Path lotFile = reviewDir.resolve("lote-atual.md");

            // 1. leitura (qualquer falha sai com 1 sem gravar nada)
            List<SourceHymn> sources = new AdoniasV3Reader().read(source);
            Corrections corrections = CorrectionsFile.readIfExists(correctionsFile);
            OldForms oldForms = OldForms.readIfExists(oldFormsFile);
            var dictionary = HunspellDictionary.load(dictionaryDir.resolve("pt_BR.aff"),
                    dictionaryDir.resolve("pt_BR.dic"));

            // 2. decisões do lote preenchido
            List<String> incorporated = new ArrayList<>();
            List<String> obsolete = new ArrayList<>();
            Analysis analysis = analyze(sources, corrections, oldForms, dictionary);
            if (Files.isRegularFile(lotFile)) {
                ParsedLot lot = LotParser.parse(Files.readString(lotFile, StandardCharsets.UTF_8));
                String lotBatch = lot.batchId() == null ? nextBatchId(reviewDir) : lot.batchId();
                var result = DecisionIncorporator.incorporate(lot, analysis.state().pending(), corrections,
                        lotBatch);
                if (!result.ok()) {
                    err.println("O lote tem erros de preenchimento; nada foi gravado (corrija "
                            + lotFile + " e rode de novo):");
                    result.errors().forEach(e -> err.println("  - " + e));
                    return EXIT_FAILURE;
                }
                result.warnings().forEach(w -> out.println("Aviso: " + w));
                obsolete.addAll(result.obsolete());
                if (!result.incorporated().isEmpty() || !result.obsolete().isEmpty()) {
                    DecisionIncorporator.commit(result, correctionsFile, oldFormsFile);
                    archive(lotFile, reviewDir.resolve("lotes"), lotBatch);
                    incorporated.addAll(result.incorporated());
                    corrections = CorrectionsFile.read(correctionsFile);
                    oldForms = OldForms.readIfExists(oldFormsFile);
                    analysis = analyze(sources, corrections, oldForms, dictionary);
                    out.println("Decisões incorporadas: " + incorporated.size()
                            + (obsolete.isEmpty() ? "" : " (obsoletas ignoradas: " + obsolete.size() + ")"));
                }
            }

            // 3-4. achados, relatório e novo lote
            Files.createDirectories(reviewDir);
            ReviewState.State state = analysis.state();
            Files.writeString(reviewDir.resolve("achados.md"), LotWriter.render("achados", state.pending()),
                    StandardCharsets.UTF_8);

            List<Finding> lot = onlyIncorporate ? List.of()
                    : ReviewState.selectLot(state.pending(), hymnLimit, confidence, category);
            String batchId = nextBatchId(reviewDir);
            if (lot.isEmpty()) {
                Files.deleteIfExists(lotFile);
            } else {
                Files.writeString(lotFile, LotWriter.render(batchId, lot), StandardCharsets.UTF_8);
            }
            int lotHymns = (int) lot.stream().map(Finding::hymn).distinct().count();

            String report = ReviewReportWriter.render(new ReviewReportWriter.Input(
                    OffsetDateTime.of(now, ZoneId.systemDefault().getRules().getOffset(now)), state,
                    analysis.applied(), analysis.notApplied(), incorporated, obsolete, batchId, lot.size(),
                    lotHymns));
            var saved = ReportHistory.save(report, reviewDir.resolve("relatorios"), "revisao",
                    work.resolve("revisao-letras.md"), true, false, now);

            // 5. resumo no terminal
            summary(state, lot, lotHymns, analysis.wholeLineExcerpts(), saved.message(), lotFile);
            return EXIT_OK;
        }

        private Analysis analyze(List<SourceHymn> sources, Corrections corrections, OldForms oldForms,
                                 HunspellDictionary dictionary) {
            List<NormalizedHymn> raw = new ArrayList<>();
            List<NormalizedHymn> current = new ArrayList<>();
            Set<Integer> seen = new HashSet<>();
            for (SourceHymn s : sources) {
                if (s.number() == null || !seen.add(s.number())) {
                    continue;
                }
                if (HymnNormalizer.normalize(s) instanceof NormalizedHymn r
                        && HymnNormalizer.normalize(s, corrections) instanceof NormalizedHymn c) {
                    raw.add(r);
                    current.add(c);
                }
            }
            var bare = new SpellingChecker(dictionary, OldForms.empty());
            var full = new SpellingChecker(dictionary, oldForms);
            var state = ReviewState.compute(raw, current, corrections, bare, full);

            List<CorrectionOutcome> applied = new ArrayList<>();
            List<CorrectionOutcome> notApplied = new ArrayList<>();
            Set<Integer> numbers = new HashSet<>();
            for (NormalizedHymn n : current) {
                numbers.add(n.hymn().number());
                applied.addAll(n.appliedCorrections());
                notApplied.addAll(n.ineffectiveCorrections());
            }
            corrections.titles().stream().filter(t -> !numbers.contains(t.hymn())).forEach(t -> notApplied.add(
                    CorrectionOutcome.of(CorrectionOutcome.Status.NO_EFFECT, "hino não importado", t)));
            corrections.corrections().stream().filter(c -> !numbers.contains(c.hymn())).forEach(c -> notApplied.add(
                    CorrectionOutcome.of(CorrectionOutcome.Status.NO_EFFECT, "hino não importado", c)));
            return new Analysis(state, applied, notApplied, wholeLineCount(state.pending(), current));
        }

        /** Quantos trechos pendentes cobrem a linha inteira de um verso (linha de mais de uma palavra). */
        private static long wholeLineCount(List<Finding> findings, List<NormalizedHymn> hymns) {
            Map<Integer, NormalizedHymn> byNumber = new HashMap<>();
            hymns.forEach(h -> byNumber.put(h.hymn().number(), h));
            long count = 0;
            for (Finding f : findings) {
                if (f.isTitle()) {
                    continue;
                }
                String line = byNumber.get(f.hymn()).groups().get(f.block() - 1).lines().get(f.line() - 1);
                if (f.excerpt().equals(line) && line.strip().split("\\s+").length > 1) {
                    count++;
                }
            }
            return count;
        }

        private String nextBatchId(Path reviewDir) throws IOException {
            String date = DateTimeFormatter.ISO_LOCAL_DATE.format(now);
            long archived = 0;
            Path lots = reviewDir.resolve("lotes");
            if (Files.isDirectory(lots)) {
                try (Stream<Path> files = Files.list(lots)) {
                    archived = files.filter(p -> p.getFileName().toString().startsWith("lote-" + date + "-")).count();
                }
            }
            return String.format("%s-%02d", date, archived + 1);
        }

        private static void archive(Path lotFile, Path lotsDir, String batchId) throws IOException {
            Files.createDirectories(lotsDir);
            Path target = lotsDir.resolve("lote-" + batchId + ".md");
            for (int i = 1; Files.exists(target); i++) {
                target = lotsDir.resolve("lote-" + batchId + "-" + i + ".md");
            }
            Files.move(lotFile, target, StandardCopyOption.REPLACE_EXISTING);
        }

        private void summary(ReviewState.State state, List<Finding> lot, int lotHymns, long wholeLine,
                             String reportMessage, Path lotFile) {
            out.println("Revisão das letras (brutos | corrigidos | aceitos | formas antigas | pendentes):");
            for (Row r : state.rows()) {
                out.println(String.format("  %-22s %6d %6d %6d %6d %6d", r.category(), r.raw(), r.corrected(),
                        r.accepted(), r.oldForms(), r.pending()));
            }
            out.println("Pendentes: " + state.totalPending());
            out.println("Relatório: " + reportMessage);
            if (lot.isEmpty()) {
                out.println(onlyIncorporate ? "Lote: não gerado (--so-incorporar)"
                        : "Lote: nenhum achado pendente no filtro");
            } else {
                out.println("Lote: " + lot.size() + " achados em " + lotHymns + " hinos -> " + lotFile);
            }
            out.println("trechos que cobrem linha inteira: " + wholeLine);
            out.println("Lembrete: rode .\\importar-hinos para levar as correções ao banco.");
        }
    }

    private record Analysis(ReviewState.State state, List<CorrectionOutcome> applied,
                            List<CorrectionOutcome> notApplied, long wholeLineExcerpts) {
    }
}
