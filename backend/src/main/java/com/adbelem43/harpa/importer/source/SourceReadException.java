package com.adbelem43.harpa.importer.source;

/** Falha ao ler o arquivo da fonte; a mensagem é em português e pode ser mostrada ao operador. */
public class SourceReadException extends RuntimeException {

    public SourceReadException(String message) {
        super(message);
    }

    public SourceReadException(String message, Throwable cause) {
        super(message, cause);
    }
}
