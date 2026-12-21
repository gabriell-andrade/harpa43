package com.adbelem43.harpa.service;

import org.springframework.stereotype.Service;

import com.adbelem43.harpa.model.Hymn;
import com.adbelem43.harpa.repository.HymnRepository;

@Service
public class HymnService {

	private final HymnRepository repository;

	public HymnService(HymnRepository repository) {
		this.repository = repository;
	}

	public Hymn findByNumber(int number) {
		if (number <= 0) {
			throw new InvalidHymnNumberException(String.valueOf(number));
		}
		return repository.findByNumber(number).orElseThrow(() -> new HymnNotFoundException(number));
	}
}
