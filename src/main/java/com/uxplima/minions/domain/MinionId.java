package com.uxplima.minions.domain;

import java.util.Objects;
import java.util.UUID;

public record MinionId(UUID value) {

    public MinionId {
        Objects.requireNonNull(value, "value");
    }

    public static MinionId fresh() {
        return new MinionId(UUID.randomUUID());
    }

    public static MinionId parse(String text) {
        Objects.requireNonNull(text, "text");
        try {
            return new MinionId(UUID.fromString(text.trim()));
        } catch (IllegalArgumentException notAnIdentity) {
            throw new IllegalArgumentException("not a minion id: " + text, notAnIdentity);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
