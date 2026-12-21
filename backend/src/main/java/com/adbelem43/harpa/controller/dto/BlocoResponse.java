package com.adbelem43.harpa.controller.dto;

import java.util.List;

import com.adbelem43.harpa.model.HymnBlock;

public record BlocoResponse(TipoBloco tipo, List<String> linhas) {

	public static BlocoResponse from(HymnBlock block) {
		return new BlocoResponse(TipoBloco.from(block.type()), block.lines());
	}
}
