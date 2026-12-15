package com.uxplima.minions.domain.fuel;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record FuelTiers(List<FuelTier> tiers) {

    public FuelTiers {
        Objects.requireNonNull(tiers, "tiers");
        tiers = List.copyOf(tiers);
        for (int outer = 0; outer < tiers.size(); outer++) {
            for (int inner = outer + 1; inner < tiers.size(); inner++) {
                if (tiers.get(outer).id().equals(tiers.get(inner).id())) {
                    throw new IllegalArgumentException(
                            "two fuel tiers share the id " + tiers.get(outer).id());
                }
            }
        }
    }

    public static FuelTiers none() {
        return new FuelTiers(List.of());
    }

    public Optional<FuelTier> forItem(String material) {
        Objects.requireNonNull(material, "material");
        return tiers.stream().filter(tier -> tier.matches(material)).findFirst();
    }

    public Optional<FuelTier> byId(String id) {
        Objects.requireNonNull(id, "id");
        return tiers.stream().filter(tier -> tier.id().equals(id)).findFirst();
    }

    public boolean isEmpty() {
        return tiers.isEmpty();
    }
}
