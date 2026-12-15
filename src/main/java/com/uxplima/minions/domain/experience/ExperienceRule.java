package com.uxplima.minions.domain.experience;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import com.uxplima.minions.domain.stock.StockItem;

public record ExperienceRule(boolean enabled, int perAction, Map<String, Integer> perMaterial) {

    private static final ExperienceRule NONE = new ExperienceRule(false, 0, Map.of());

    public ExperienceRule {
        if (perAction < 0) {
            throw new IllegalArgumentException("experience per action is never negative, got: " + perAction);
        }
        Objects.requireNonNull(perMaterial, "perMaterial");
        Map<String, Integer> upper = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : perMaterial.entrySet()) {
            if (entry.getValue() < 0) {
                throw new IllegalArgumentException(
                        "experience for " + entry.getKey() + " is never negative, got: " + entry.getValue());
            }
            upper.put(entry.getKey().trim().toUpperCase(Locale.ROOT), entry.getValue());
        }
        perMaterial = Map.copyOf(upper);
    }

    public static ExperienceRule none() {
        return NONE;
    }

    public int forAction(List<StockItem> produced) {
        Objects.requireNonNull(produced, "produced");
        if (!enabled) {
            return 0;
        }
        int total = perAction;
        for (StockItem item : produced) {
            Integer each = perMaterial.get(item.material());
            if (each != null) {
                total = Math.addExact(total, Math.multiplyExact(each, item.amount()));
            }
        }
        return total;
    }
}
