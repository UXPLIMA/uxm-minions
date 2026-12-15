package com.uxplima.minions.domain;

import java.util.Locale;

public enum Destination {
    INTERNAL,

    SELL,

    CHEST;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Destination parse(String text) {
        for (Destination destination : values()) {
            if (destination.name().equalsIgnoreCase(text.trim())) {
                return destination;
            }
        }
        throw new IllegalArgumentException("not a destination: " + text);
    }

    public Destination next() {
        return switch (this) {
            case INTERNAL -> SELL;
            case SELL -> CHEST;
            case CHEST -> INTERNAL;
        };
    }

    public static int count() {
        return values().length;
    }
}
