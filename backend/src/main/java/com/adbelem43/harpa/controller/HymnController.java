package com.adbelem43.harpa.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.adbelem43.harpa.controller.dto.HinoResponse;
import com.adbelem43.harpa.service.HymnService;

@RestController
@RequestMapping("/hinos")
public class HymnController {

	private final HymnService service;

	public HymnController(HymnService service) {
		this.service = service;
	}

	@GetMapping("/{numero}")
	public HinoResponse buscar(@PathVariable("numero") int numero) {
		return HinoResponse.from(service.findByNumber(numero));
	}
}
