package com.adbelem43.harpa.model;

import java.util.List;

public record HymnBlock(BlockType type, List<String> lines) {

	public HymnBlock {
		lines = List.copyOf(lines);
	}
}
