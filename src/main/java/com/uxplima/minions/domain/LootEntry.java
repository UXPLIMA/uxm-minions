package com.uxplima.minions.domain;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.random.RandomGenerator;

public record LootEntry(String material, int weight, int min, int max) {

    public LootEntry {
        Objects.requireNonNull(material, "material");
        if (material.isBlank()) {
            throw new IllegalArgumentException("a loot line names a material");
        }
        material = material.toUpperCase(Locale.ROOT);
        if (weight < 1) {
            throw new IllegalArgumentException("a loot line has a weight of at least 1, got: " + weight);
        }
        if (min < 1) {
            throw new IllegalArgumentException("a loot line yields at least one item, got: " + min);
        }
        if (max < min) {
            throw new IllegalArgumentException("a loot line's max is at least its min, got: " + max);
        }
    }

    public int roll(RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        return min == max ? min : random.nextInt(min, max + 1);
    }

    public static LootEntry draw(List<LootEntry> table, RandomGenerator random) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(random, "random");
        if (table.isEmpty()) {
            throw new IllegalStateException("an empty loot table draws nothing");
        }
        int total = 0;
        for (LootEntry entry : table) {
            total += entry.weight();
        }
        int roll = random.nextInt(total);
        for (LootEntry entry : table) {
            roll -= entry.weight();
            if (roll < 0) {
                return entry;
            }
        }
        return table.get(table.size() - 1);
    }
}
