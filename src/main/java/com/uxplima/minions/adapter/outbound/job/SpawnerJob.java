package com.uxplima.minions.adapter.outbound.job;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;

import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.application.port.WorkArea;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionLevel;

public final class SpawnerJob {

    private final Map<String, MinionId> driven = new ConcurrentHashMap<>();

    JobRunner.Yield drive(World world, Minion minion, MinionLevel level, WorkArea area) {
        Block block = BukkitJobRunner.blockAt(world, minion.target());
        if (block == null || !area.covers(block.getX(), block.getZ())) {
            return JobRunner.Yield.blocked("no-spawner");
        }
        if (!(block.getState(false) instanceof CreatureSpawner spawner)) {
            return JobRunner.Yield.blocked("no-spawner");
        }
        driven.put(keyOf(world.getName(), block.getX(), block.getY(), block.getZ()), minion.id());
        spawner.setDelay(0);
        spawner.update(true, false);
        return JobRunner.Yield.of(List.of());
    }

    public Optional<MinionId> driverOf(String world, int x, int y, int z) {
        Objects.requireNonNull(world, "world");
        return Optional.ofNullable(driven.get(keyOf(world, x, y, z)));
    }

    public void forget(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        driven.values().removeIf(minion::equals);
    }

    private static String keyOf(String world, int x, int y, int z) {
        return world + ":" + x + ":" + y + ":" + z;
    }
}
