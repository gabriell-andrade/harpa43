package com.adbelem43.harpa.importer.review;

import com.adbelem43.harpa.importer.review.SuggestionRules.Edit;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Escreve o lote em Markdown, um bloco por achado, para o Gerente preencher (DT-07). Só trechos curtos aparecem
 * (nunca a linha inteira). O ID e a posição do cabeçalho são a chave da decisão.
 */
public final class LotWriter {

    public static final String SEPARATOR = " · ";

    private LotWriter() {
    }

    public static String render(String batchId, List<Finding> findings) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Lote de revisão ").append(batchId).append("\n\n");
        sb.append("Preencha `decisão` em cada achado e rode `.\\revisar-letras` de novo. Não mexa no ID nem na"
                + " posição do cabeçalho.\n\n");
        sb.append("- `S`: aceita a sugestão.\n");
        sb.append("- `C`: corrige com o texto de `correção` (substitui o trecho mostrado).\n");
        sb.append("- `A`: aceita como está.\n");
        sb.append("- `F`: aceita como forma antiga (só ortografia; vale para todos os hinos).\n");
        sb.append("- vazio: pula; o achado volta no próximo lote.\n");
        sb.append("- Título duvidoso: `S` mantém o título formatado; `C` define o título final.\n\n");
        int id = 1;
        for (Finding f : findings) {
            sb.append(entry(String.format("A-%04d", id++), f)).append('\n');
        }
        return sb.toString();
    }

    private static String entry(String id, Finding f) {
        StringBuilder sb = new StringBuilder("### ").append(id).append(SEPARATOR).append("hino ").append(f.hymn())
                .append(SEPARATOR);
        if (f.isTitle()) {
            sb.append("título");
        } else {
            sb.append("bloco ").append(f.block()).append(screen(f)).append(SEPARATOR).append("linha ")
                    .append(f.line());
        }
        sb.append(SEPARATOR).append(f.category()).append(SEPARATOR).append(f.confidence().label()).append('\n');
        if (f.isTitle()) {
            sb.append("- título da fonte: «").append(f.detail()).append("»\n");
            sb.append("- título formatado: «").append(f.excerpt()).append("»\n");
        } else {
            sb.append("- trecho: «").append(f.excerpt()).append("»\n");
        }
        sb.append("- sugestão: ").append(f.suggestion() == null ? "revisar" : "«" + f.suggestion().text() + "»")
                .append('\n');
        if (f.suggestion() != null) {
            for (Edit e : f.suggestion().extra()) {
                sb.append("- sugestão (linha anterior): «").append(e.from()).append("» → «").append(e.to())
                        .append("»\n");
            }
        }
        sb.append("- decisão:\n- correção:\n");
        return sb.toString();
    }

    private static String screen(Finding f) {
        List<Integer> screen = f.screenBlocks();
        boolean differs = !(screen.size() == 1 && screen.get(0) == f.block());
        if (f.chorus()) {
            return " (coro; na tela: " + join(screen) + ")";
        }
        return differs && !screen.isEmpty() ? " (na tela: " + join(screen) + ")" : "";
    }

    private static String join(List<Integer> numbers) {
        return numbers.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }
}
