package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.correction.Corrections;
import com.adbelem43.harpa.importer.correction.Corrections.Accepted;
import com.adbelem43.harpa.importer.correction.Corrections.TextCorrection;
import com.adbelem43.harpa.importer.correction.Corrections.TitleCorrection;
import com.adbelem43.harpa.importer.correction.CorrectionsFile;
import com.adbelem43.harpa.importer.review.LotParser.Entry;
import com.adbelem43.harpa.importer.review.LotParser.ParsedLot;
import com.adbelem43.harpa.importer.review.SuggestionRules.Edit;
import com.adbelem43.harpa.importer.review.spelling.OldForms;
import com.adbelem43.harpa.importer.text.Excerpt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Leva as decisões do lote para {@code correcoes.json} e {@code formas-antigas.txt} (DT-07), tudo ou nada: havendo
 * qualquer erro de preenchimento, nada é gravado. Decisão de achado que não existe mais é ignorada e listada como
 * obsoleta. Códigos: S (sugestão), C (correção própria), A (aceito como está), F (forma antiga, só ortografia).
 */
public final class DecisionIncorporator {

    /**
     * @param errors        erros de preenchimento (com o ID); se não vazio, nada deve ser gravado
     * @param obsolete      decisões de achados que não existem mais
     * @param warnings      avisos (ex.: correção com mais de 40 caracteres), não impedem a gravação
     * @param incorporated  descrição curta de cada decisão incorporada
     * @param corrections   o novo conteúdo de correcoes.json
     * @param newOldForms   palavras novas para formas-antigas.txt
     */
    public record Result(List<String> errors, List<String> obsolete, List<String> warnings,
                         List<String> incorporated, Corrections corrections, List<String> newOldForms) {
        public boolean ok() {
            return errors.isEmpty();
        }
    }

    private DecisionIncorporator() {
    }

    public static Result incorporate(ParsedLot lot, List<Finding> pending, Corrections current, String batchId) {
        List<String> errors = new ArrayList<>(lot.errors());
        List<String> obsolete = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<String> incorporated = new ArrayList<>();
        List<TitleCorrection> titles = new ArrayList<>(current.titles());
        List<TextCorrection> texts = new ArrayList<>(current.corrections());
        List<Accepted> accepted = new ArrayList<>(current.accepted());
        TreeSet<String> forms = new TreeSet<>();

        for (Entry e : lot.entries()) {
            String code = e.decision().toUpperCase(Locale.ROOT);
            if (code.isEmpty()) {
                continue;
            }
            if (!List.of("S", "C", "A", "F").contains(code)) {
                errors.add(e.id() + ": código de decisão desconhecido (use S, C, A ou F)");
                continue;
            }
            if (code.equals("C") && e.correction().isBlank()) {
                errors.add(e.id() + ": decisão C sem texto em correção");
                continue;
            }
            if (code.equals("C") && e.correction().equals(e.excerpt())) {
                errors.add(e.id() + ": a correção é igual ao trecho");
                continue;
            }
            if (code.equals("F") && e.category() != Category.ORTOGRAFIA) {
                errors.add(e.id() + ": decisão F só vale para ortografia");
                continue;
            }
            Finding f = pending.stream().filter(p -> matches(p, e)).findFirst().orElse(null);
            if (f == null) {
                obsolete.add(e.id() + " (hino " + e.hymn() + (e.block() == 0 ? ", título" : ", bloco " + e.block()
                        + ", linha " + e.line()) + ", " + e.category() + "): achado não existe mais");
                continue;
            }
            if (code.equals("S") && f.suggestion() == null) {
                errors.add(e.id() + ": decisão S, mas o achado não tem sugestão (use C, A ou deixe vazio)");
                continue;
            }
            switch (code) {
                case "S" -> {
                    if (f.isTitle()) {
                        titles.add(title(f, f.suggestion().text(), batchId));
                    } else {
                        texts.add(text(f, 0, f.excerpt(), f.occurrence(), f.suggestion().text(), batchId));
                        for (Edit extra : f.suggestion().extra()) {
                            texts.add(text(f, extra.lineOffset(), extra.from(), extra.occurrence(), extra.to(),
                                    batchId));
                        }
                    }
                }
                case "C" -> {
                    if (f.isTitle()) {
                        titles.add(title(f, e.correction(), batchId));
                    } else {
                        texts.add(text(f, 0, f.excerpt(), f.occurrence(), e.correction(), batchId));
                    }
                    if (e.correction().length() > Excerpt.MAX_CHARS) {
                        warnings.add(e.id() + ": a correção tem mais de " + Excerpt.MAX_CHARS + " caracteres");
                    }
                }
                case "A" -> {
                    if (f.isTitle()) {
                        titles.add(title(f, f.excerpt(), batchId));
                    } else {
                        accepted.add(new Accepted(f.hymn(), f.block(), f.line(), f.category().name(), f.excerpt(),
                                batchId));
                    }
                }
                default -> forms.add(f.problem().toLowerCase(Locale.forLanguageTag("pt-BR")));
            }
            incorporated.add(e.id() + " " + code + " (hino " + f.hymn() + ", " + f.category() + ")");
        }
        return new Result(errors, obsolete, warnings, incorporated,
                new Corrections(titles, texts, accepted), new ArrayList<>(forms));
    }

    /**
     * Grava correcoes.json e formas-antigas.txt juntos: escreve os dois em arquivos temporários e só então troca. Se
     * qualquer escrita falhar, nenhum dos dois é trocado.
     */
    public static void commit(Result result, Path correctionsFile, Path oldFormsFile) throws IOException {
        if (!result.ok()) {
            throw new IllegalStateException("resultado com erros não pode ser gravado");
        }
        Path correctionsTmp = correctionsFile.resolveSibling(correctionsFile.getFileName() + ".tmp");
        Path formsTmp = oldFormsFile.resolveSibling(oldFormsFile.getFileName() + ".tmp");
        try {
            Files.writeString(correctionsTmp, CorrectionsFile.render(result.corrections()), StandardCharsets.UTF_8);
            String forms = OldForms.renderWith(oldFormsFile, result.newOldForms());
            if (forms != null) {
                Files.writeString(formsTmp, forms, StandardCharsets.UTF_8);
            }
            Files.move(correctionsTmp, correctionsFile, StandardCopyOption.REPLACE_EXISTING);
            if (forms != null) {
                Files.move(formsTmp, oldFormsFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(correctionsTmp);
            Files.deleteIfExists(formsTmp);
            throw e;
        }
    }

    private static boolean matches(Finding f, Entry e) {
        return f.hymn() == e.hymn() && f.block() == e.block() && f.line() == e.line()
                && f.category() == e.category() && f.excerpt().equals(e.excerpt());
    }

    private static TitleCorrection title(Finding f, String to, String batch) {
        return new TitleCorrection(f.hymn(), f.excerpt(), to, f.category().name(), batch);
    }

    private static TextCorrection text(Finding f, int lineOffset, String from, int occurrence, String to,
                                       String batch) {
        return new TextCorrection(f.hymn(), f.block(), f.line() + lineOffset, from, to, occurrence,
                f.category().name(), batch);
    }
}
