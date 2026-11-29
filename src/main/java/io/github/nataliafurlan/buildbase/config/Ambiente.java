package io.github.nataliafurlan.buildbase.config;

import java.util.Locale;
import java.util.Map;

public enum Ambiente {
    LOCAL,
    PROD;

    public static Ambiente atual() {
        return identificar(System.getenv());
    }

    static Ambiente identificar(Map<String, String> variaveis) {
        String valor = variaveis.getOrDefault("BUILDBASE_ENV", "LOCAL");
        try {
            return valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("BUILDBASE_ENV deve ser LOCAL ou PROD.");
        }
    }
}
