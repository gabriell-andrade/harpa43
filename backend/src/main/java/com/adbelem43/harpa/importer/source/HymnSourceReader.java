package com.adbelem43.harpa.importer.source;

import java.nio.file.Path;
import java.util.List;

/** Lê um arquivo de uma fonte de hinos e devolve o modelo neutro. */
public interface HymnSourceReader {

    /** @throws SourceReadException arquivo ausente, ilegível ou com formato inválido */
    List<SourceHymn> read(Path file);
}
