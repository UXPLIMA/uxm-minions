package com.uxplima.minions.domain;

public record MinionName(String value) {

    public static final int MAX_LENGTH = 32;

    public MinionName {
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        value = value.strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("a minion name must hold at least one character");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "a minion name is at most " + MAX_LENGTH + " characters, got: " + value.length());
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
