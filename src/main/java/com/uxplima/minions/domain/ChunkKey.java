package com.uxplima.minions.domain;

import java.util.Objects;

public record ChunkKey(String world, int x, int z) {

    public ChunkKey {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("world must not be blank");
        }
    }

    public BlockPosition centre() {
        return new BlockPosition(world, x * 16 + 8, 64, z * 16 + 8);
    }
}
