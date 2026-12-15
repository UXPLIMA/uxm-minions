package com.uxplima.minions.adapter.outbound.config;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.spongepowered.configurate.ConfigurationNode;

public final class ContentLines {

    private static volatile Map<Locale, Map<String, String>> lines = Map.of();
    private static volatile Locale fallback = Locale.ENGLISH;

    private ContentLines() {}

    public static void use(Map<Locale, Map<String, String>> entries, Locale defaultLocale) {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(defaultLocale, "defaultLocale");
        Map<Locale, Map<String, String>> copy = new LinkedHashMap<>();
        entries.forEach((locale, written) -> copy.put(locale, Map.copyOf(written)));
        lines = Map.copyOf(copy);
        fallback = defaultLocale;
    }

    static Map<Locale, String> names(ConfigurationNode node, Function<String, Locale> localeOf) {
        Map<Locale, String> names = new LinkedHashMap<>();
        if (node.isMap()) {
            node.childrenMap().forEach((tag, value) -> {
                String written = value.getString("");
                if (!written.isBlank()) {
                    names.put(localeOf.apply(String.valueOf(tag)), written);
                }
            });
            return names;
        }
        String written = node.getString("");
        if (written.isBlank()) {
            return names;
        }
        if (written.startsWith("@")) {
            String path = written.substring(1);
            lines.forEach((locale, entries) -> {
                String line = entries.get(path);
                if (line != null) {
                    names.put(locale, line);
                }
            });
        }
        if (names.isEmpty()) {
            names.put(fallback, written);
        }
        return names;
    }
}
