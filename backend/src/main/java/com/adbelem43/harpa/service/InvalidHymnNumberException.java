package com.adbelem43.harpa.service;

public class InvalidHymnNumberException extends RuntimeException {

	private final String received;

	public InvalidHymnNumberException(String received) {
		super("Invalid hymn number: " + received);
		this.received = received;
	}

	public String getReceived() {
		return received;
	}
}
