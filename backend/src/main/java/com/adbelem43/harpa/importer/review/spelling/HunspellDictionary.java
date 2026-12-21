package com.adbelem43.harpa.importer.review.spelling;

import org.apache.lucene.analysis.hunspell.Dictionary;
import org.apache.lucene.analysis.hunspell.Hunspell;
import org.apache.lucene.store.ByteBuffersDirectory;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;

/** Dicionário Hunspell (.aff + .dic) lido com Lucene, em Java puro. Tolera BOM UTF-8 nos dois arquivos. */
public final class HunspellDictionary implements SpellingDictionary {

    private final Hunspell hunspell;

    private HunspellDictionary(Hunspell hunspell) {
        this.hunspell = hunspell;
    }

    /** Carrega o par de arquivos; falha com {@link IOException} se algum não existe ou não pode ser lido. */
    public static HunspellDictionary load(Path aff, Path dic) throws IOException {
        if (!Files.isRegularFile(aff) || !Files.isRegularFile(dic)) {
            throw new IOException("Dicionário não encontrado: " + aff + " / " + dic);
        }
        try (InputStream affix = skipBom(Files.newInputStream(aff));
             InputStream words = skipBom(Files.newInputStream(dic));
             ByteBuffersDirectory temp = new ByteBuffersDirectory()) {
            Dictionary dictionary = new Dictionary(temp, "harpa-hunspell", affix, words);
            return new HunspellDictionary(new Hunspell(dictionary));
        } catch (ParseException e) {
            throw new IOException("Dicionário inválido (" + aff + "): " + e.getMessage(), e);
        }
    }

    @Override
    public boolean contains(String word) {
        return hunspell.spell(word);
    }

    private static InputStream skipBom(InputStream in) throws IOException {
        BufferedInputStream buffered = new BufferedInputStream(in);
        buffered.mark(3);
        byte[] head = buffered.readNBytes(3);
        if (!(head.length == 3 && (head[0] & 0xFF) == 0xEF && (head[1] & 0xFF) == 0xBB && (head[2] & 0xFF) == 0xBF)) {
            buffered.reset();
        }
        return buffered;
    }
}
