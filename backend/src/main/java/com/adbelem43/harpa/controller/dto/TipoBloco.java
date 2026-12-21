package com.adbelem43.harpa.controller.dto;

import com.adbelem43.harpa.model.BlockType;

public enum TipoBloco {
	ESTROFE,
	CORO;

	public static TipoBloco from(BlockType type) {
		return switch (type) {
			case VERSE -> ESTROFE;
			case CHORUS -> CORO;
		};
	}
}
