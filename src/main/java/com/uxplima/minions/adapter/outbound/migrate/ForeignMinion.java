package com.uxplima.minions.adapter.outbound.migrate;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Facing;

public record ForeignMinion(
        UUID owner,
        String type,
        BlockPosition position,
        Facing facing,
        int level,
        Optional<String> name,
        Optional<BlockPosition> linkedChest) {

    public ForeignMinion {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(facing, "facing");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(linkedChest, "linkedChest");
    }

    public static Facing facingOfYaw(double yaw) {
        double turned = ((yaw % 360) + 360) % 360;
        if (turned < 45 || turned >= 315) {
            return Facing.SOUTH;
        }
        if (turned < 135) {
            return Facing.WEST;
        }
        if (turned < 225) {
            return Facing.NORTH;
        }
        return Facing.EAST;
    }
}
