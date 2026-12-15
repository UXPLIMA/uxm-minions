package com.uxplima.minions.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.minions.domain.fuel.FuelCharge;
import org.jspecify.annotations.Nullable;

public record Minion(
        MinionId id,
        UUID owner,
        MinionTypeId type,
        int level,
        BlockPosition position,
        Facing facing,
        Optional<MinionName> name,
        String skin,
        FuelCharge fuel,
        long actionsPerformed,
        Destination destination,
        Optional<BlockPosition> linkedContainer) {

    public Minion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(type, "type");
        if (level < 1) {
            throw new IllegalArgumentException("a minion starts at level 1, got: " + level);
        }
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(facing, "facing");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(skin, "skin");
        Objects.requireNonNull(fuel, "fuel");
        if (actionsPerformed < 0) {
            throw new IllegalArgumentException("an action count is never negative, got: " + actionsPerformed);
        }
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(linkedContainer, "linkedContainer");
    }

    public static Minion placed(
            MinionId id, UUID owner, MinionTypeId type, BlockPosition position, Facing facing, String skin) {
        return new Minion(
                id,
                owner,
                type,
                1,
                position,
                facing,
                Optional.empty(),
                skin,
                FuelCharge.empty(),
                0L,
                Destination.INTERNAL,
                Optional.empty());
    }

    public Minion standingAt(BlockPosition where, Facing way, UUID holder) {
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(way, "way");
        Objects.requireNonNull(holder, "holder");
        return new Minion(
                id, holder, type, level, where, way, name, skin, fuel, actionsPerformed, destination, linkedContainer);
    }

    public ChunkKey chunk() {
        return position.chunk();
    }

    public BlockPosition target() {
        return position.step(facing);
    }

    public Minion afterAction(FuelCharge spent) {
        Objects.requireNonNull(spent, "spent");
        return new Minion(
                id,
                owner,
                type,
                level,
                position,
                facing,
                name,
                skin,
                spent,
                actionsPerformed + 1,
                destination,
                linkedContainer);
    }

    public Minion facing(Facing next) {
        Objects.requireNonNull(next, "next");
        return new Minion(
                id,
                owner,
                type,
                level,
                position,
                next,
                name,
                skin,
                fuel,
                actionsPerformed,
                destination,
                linkedContainer);
    }

    public Minion atLevel(int next) {
        if (next <= level) {
            throw new IllegalArgumentException("an upgrade raises the level, got: " + next + " from " + level);
        }
        return new Minion(
                id,
                owner,
                type,
                next,
                position,
                facing,
                name,
                skin,
                fuel,
                actionsPerformed,
                destination,
                linkedContainer);
    }

    public Minion sendingTo(Destination next, @Nullable BlockPosition container) {
        Objects.requireNonNull(next, "next");
        return new Minion(
                id,
                owner,
                type,
                level,
                position,
                facing,
                name,
                skin,
                fuel,
                actionsPerformed,
                next,
                Optional.ofNullable(container));
    }

    public Minion fuelled(FuelCharge charge) {
        Objects.requireNonNull(charge, "charge");
        return new Minion(
                id,
                owner,
                type,
                level,
                position,
                facing,
                name,
                skin,
                charge,
                actionsPerformed,
                destination,
                linkedContainer);
    }

    public Minion named(@Nullable MinionName next) {
        return new Minion(
                id,
                owner,
                type,
                level,
                position,
                facing,
                Optional.ofNullable(next),
                skin,
                fuel,
                actionsPerformed,
                destination,
                linkedContainer);
    }

    public Minion wearing(String nextSkin) {
        Objects.requireNonNull(nextSkin, "nextSkin");
        return new Minion(
                id,
                owner,
                type,
                level,
                position,
                facing,
                name,
                nextSkin,
                fuel,
                actionsPerformed,
                destination,
                linkedContainer);
    }
}
