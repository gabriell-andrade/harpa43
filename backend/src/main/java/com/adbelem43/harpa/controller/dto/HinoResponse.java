package com.adbelem43.harpa.controller.dto;

import java.util.List;

import com.adbelem43.harpa.model.Hymn;

public record HinoResponse(int numero, String titulo, List<BlocoResponse> blocos) {

	public static HinoResponse from(Hymn hymn) {
		return new HinoResponse(hymn.number(), hymn.title(),
				hymn.blocks().stream().map(BlocoResponse::from).toList());
	}
}
