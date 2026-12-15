package com.uxplima.minions.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public record MinionTypeId(String value) {

    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9-]{1,32}$");

    public MinionTypeId {
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        value = value.toLowerCase(Locale.ROOT);
        if (!ALLOWED.matcher(value).matches()) {
            throw new IllegalArgumentException("a type id must match " + ALLOWED.pattern() + ", got: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
