package com.adbelem43.harpa.importer.review;

import java.util.Locale;

/** Confiança do achado, da mais alta para a mais baixa. */
public enum Confidence {
    ALTA("alta"),
    MEDIA("media"),
    BAIXA("baixa");

    private final String label;

    Confidence(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Aceita "alta", "media"/"média" e "baixa" (sem diferenciar maiúsculas); nulo se não reconhece. */
    public static Confidence parse(String text) {
        if (text == null) {
            return null;
        }
        String t = text.strip().toLowerCase(Locale.ROOT).replace("é", "e");
        for (Confidence c : values()) {
            if (c.label.equals(t)) {
                return c;
            }
        }
        return null;
    }
}
