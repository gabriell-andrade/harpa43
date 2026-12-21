package com.adbelem43.harpa.service;

public class HymnNotFoundException extends RuntimeException {

	private final int number;

	public HymnNotFoundException(int number) {
		super("Hymn not found: " + number);
		this.number = number;
	}

	public int getNumber() {
		return number;
	}
}
