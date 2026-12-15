package com.uxplima.minions.domain.stock;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public record CollectFilter(Set<String> refused) {

    public CollectFilter {
        Objects.requireNonNull(refused, "refused");
        Set<String> upper = new TreeSet<>();
        for (String material : refused) {
            upper.add(material.toUpperCase(Locale.ROOT));
        }
        refused = Set.copyOf(upper);
    }

    public static CollectFilter none() {
        return new CollectFilter(Set.of());
    }

    public boolean accepts(String material) {
        Objects.requireNonNull(material, "material");
        return !refused.contains(material.toUpperCase(Locale.ROOT));
    }

    public CollectFilter refusing(String material) {
        Set<String> next = new TreeSet<>(refused);
        next.add(material.toUpperCase(Locale.ROOT));
        return new CollectFilter(next);
    }

    public CollectFilter accepting(String material) {
        Set<String> next = new TreeSet<>(refused);
        next.remove(material.toUpperCase(Locale.ROOT));
        return new CollectFilter(next);
    }

    public CollectFilter toggled(String material) {
        return accepts(material) ? refusing(material) : accepting(material);
    }
}
