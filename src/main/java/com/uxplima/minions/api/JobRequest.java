package com.uxplima.minions.api;

import java.util.Objects;
import java.util.UUID;

public record JobRequest(
        UUID minion,
        UUID owner,
        String type,
        int level,
        String world,
        int x,
        int y,
        int z,
        String facing,
        int range,
        int storageSlots) {

    public JobRequest {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(facing, "facing");
        if (level < 1) {
            throw new IllegalArgumentException("a level starts at 1, got: " + level);
        }
        if (range < 1) {
            throw new IllegalArgumentException("a range is at least one block, got: " + range);
        }
        if (storageSlots < 1) {
            throw new IllegalArgumentException("a minion holds at least one slot, got: " + storageSlots);
        }
    }
}
