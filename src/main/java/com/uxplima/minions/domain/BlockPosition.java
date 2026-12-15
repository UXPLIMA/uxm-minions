package com.uxplima.minions.domain;

import java.util.Objects;

public record BlockPosition(String world, int x, int y, int z) {

    public BlockPosition {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("world must not be blank");
        }
    }

    public int chunkX() {
        return Math.floorDiv(x, 16);
    }

    public int chunkZ() {
        return Math.floorDiv(z, 16);
    }

    public ChunkKey chunk() {
        return new ChunkKey(world, chunkX(), chunkZ());
    }

    public BlockPosition step(Facing facing) {
        return new BlockPosition(world, x + facing.stepX(), y, z + facing.stepZ());
    }

    public BlockPosition step(Facing facing, int distance) {
        return new BlockPosition(world, x + facing.stepX() * distance, y, z + facing.stepZ() * distance);
    }

    public long squaredDistanceTo(BlockPosition other) {
        Objects.requireNonNull(other, "other");
        if (!world.equals(other.world)) {
            return Long.MAX_VALUE;
        }
        long dx = (long) x - other.x;
        long dy = (long) y - other.y;
        long dz = (long) z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public int distanceTo(BlockPosition other) {
        Objects.requireNonNull(other, "other");
        if (!world.equals(other.world)) {
            return Integer.MAX_VALUE;
        }
        return Math.max(Math.abs(x - other.x), Math.max(Math.abs(y - other.y), Math.abs(z - other.z)));
    }

    public BlockPosition offset(int dx, int dy, int dz) {
        return new BlockPosition(world, x + dx, y + dy, z + dz);
    }
}
