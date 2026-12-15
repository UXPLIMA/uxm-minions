package com.uxplima.minions.domain.stock;

import java.util.Locale;
import java.util.Objects;

public record StockItem(String material, int amount) {

    public StockItem {
        Objects.requireNonNull(material, "material");
        if (material.isBlank()) {
            throw new IllegalArgumentException("a stock entry names a material");
        }
        material = material.toUpperCase(Locale.ROOT);
        if (amount < 1) {
            throw new IllegalArgumentException("a stock entry holds at least one item, got: " + amount);
        }
    }

    public StockItem plus(int extra) {
        return new StockItem(material, Math.addExact(amount, extra));
    }
}
