package com.adbelem43.harpa.importer.correction;

/** O arquivo de correções não pode ser lido ou é malformado; a importação deve falhar antes de gravar. */
public class CorrectionsFileException extends RuntimeException {

    public CorrectionsFileException(String message) {
        super(message);
    }

    public CorrectionsFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
