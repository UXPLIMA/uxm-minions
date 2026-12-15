package com.uxplima.minions.domain.stock;

import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum StockOrder {
    MATERIAL("material"),

    MOST("most"),

    LEAST("least");

    private final String id;

    StockOrder(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public Comparator<StockItem> comparator() {
        return switch (this) {
            case MATERIAL -> Comparator.comparing(StockItem::material);
            case MOST -> Comparator.comparingInt(StockItem::amount).reversed().thenComparing(StockItem::material);
            case LEAST -> Comparator.comparingInt(StockItem::amount).thenComparing(StockItem::material);
        };
    }

    public StockOrder next() {
        return switch (this) {
            case MATERIAL -> MOST;
            case MOST -> LEAST;
            case LEAST -> MATERIAL;
        };
    }

    public static Optional<StockOrder> byId(@Nullable String value) {
        if (value == null) {
            return Optional.empty();
        }
        String wanted = value.trim().toLowerCase(Locale.ROOT);
        for (StockOrder order : values()) {
            if (order.id.equals(wanted)) {
                return Optional.of(order);
            }
        }
        return Optional.empty();
    }
}
