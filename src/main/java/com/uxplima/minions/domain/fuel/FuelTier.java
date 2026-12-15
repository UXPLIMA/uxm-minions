package com.uxplima.minions.domain.fuel;

import java.util.Locale;
import java.util.Objects;

public record FuelTier(String id, String item, int speedPercent, int actions) {

    public static final int MAX_SPEED_PERCENT = 90;

    public FuelTier {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(item, "item");
        if (id.isBlank()) {
            throw new IllegalArgumentException("a fuel tier carries an id");
        }
        if (item.isBlank()) {
            throw new IllegalArgumentException("fuel tier " + id + " names no item");
        }
        item = item.toUpperCase(Locale.ROOT);
        if (speedPercent < 0 || speedPercent > MAX_SPEED_PERCENT) {
            throw new IllegalArgumentException("fuel tier " + id + " must cut between 0 and " + MAX_SPEED_PERCENT
                    + " percent, got: " + speedPercent);
        }
        if (actions < 1) {
            throw new IllegalArgumentException("fuel tier " + id + " must last at least one action, got: " + actions);
        }
    }

    public boolean matches(String material) {
        Objects.requireNonNull(material, "material");
        return item.equals(material.toUpperCase(Locale.ROOT));
    }
}
