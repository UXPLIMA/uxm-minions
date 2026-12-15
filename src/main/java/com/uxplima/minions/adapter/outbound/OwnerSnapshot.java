package com.uxplima.minions.adapter.outbound;

import java.util.Map;
import java.util.Objects;

import com.uxplima.minions.domain.MinionTypeId;

public record OwnerSnapshot(int placed, Map<MinionTypeId, Integer> placedPerType, int granted, double earned) {

    public OwnerSnapshot {
        placedPerType = Map.copyOf(Objects.requireNonNull(placedPerType, "placedPerType"));
    }

    public int placedOf(MinionTypeId type) {
        Objects.requireNonNull(type, "type");
        return placedPerType.getOrDefault(type, 0);
    }
}
