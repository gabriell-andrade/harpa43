package com.adbelem43.harpa.model;

import java.util.List;

public record Hymn(int number, String title, List<HymnBlock> blocks) {

	public Hymn {
		blocks = List.copyOf(blocks);
	}
}
