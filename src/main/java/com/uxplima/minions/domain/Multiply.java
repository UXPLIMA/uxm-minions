package com.uxplima.minions.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.minions.domain.stock.StockItem;

public record Multiply(double chance, int extra) {

    private static final Multiply NONE = new Multiply(0, 0);

    public Multiply {
        if (!Double.isFinite(chance) || chance < 0 || chance > 1) {
            throw new IllegalArgumentException("a multiply chance is between zero and one, got: " + chance);
        }
        if (extra < 0) {
            throw new IllegalArgumentException("a multiply produces zero or more extra copies, got: " + extra);
        }
    }

    public static Multiply none() {
        return NONE;
    }

    public boolean applies() {
        return chance > 0 && extra > 0;
    }

    public List<StockItem> applyTo(List<StockItem> produced, double roll) {
        Objects.requireNonNull(produced, "produced");
        if (!applies() || roll >= chance || produced.isEmpty()) {
            return produced;
        }
        List<StockItem> after = new ArrayList<>(produced.size());
        for (StockItem item : produced) {
            after.add(item.plus(Math.multiplyExact(item.amount(), extra)));
        }
        return List.copyOf(after);
    }
}
