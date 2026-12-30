package com.adbelem43.harpa;

import java.util.ArrayList;
import java.util.List;

import com.adbelem43.harpa.model.BlockType;
import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.model.HymnBlock;

/**
 * Hinos fictícios, com letras inventadas, na ordem de exibição (estrofe, coro,
 * estrofe, coro, ...). Os testes que precisam deles no banco os gravam.
 */
public final class HymnFixtures {

	private HymnFixtures() {
	}

	public static Hymn hymn7() {
		return alternating(7, "Canção Fictícia do Farol",
				List.of("Coro inventado, primeira linha", "Coro inventado, segunda linha"),
				List.of(verse(1), verse(2), verse(3), verse(4)));
	}

	public static Hymn hymn467() {
		return alternating(467, "Canção Fictícia da Ponte",
				List.of("Refrão de teste, linha um", "Refrão de teste, linha dois"),
				List.of(verse(5), verse(6), verse(7), verse(8)));
	}

	private static List<String> verse(int n) {
		return List.of("Estrofe inventada " + n + ", primeira linha", "Estrofe inventada " + n + ", segunda linha");
	}

	private static Hymn alternating(int number, String title, List<String> chorus, List<List<String>> verses) {
		List<HymnBlock> blocks = new ArrayList<>();
		for (List<String> verse : verses) {
			blocks.add(new HymnBlock(BlockType.VERSE, verse));
			blocks.add(new HymnBlock(BlockType.CHORUS, chorus));
		}
		return new Hymn(number, title, blocks);
	}
}
