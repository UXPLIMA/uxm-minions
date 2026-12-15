package com.uxplima.minions.adapter.outbound.job;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.LivingEntity;

import com.uxplima.minions.domain.economy.MobOrigin;

public final class SpawnerOrigins {

    private final Map<UUID, MobOrigin> origins = new ConcurrentHashMap<>();

    public void record(UUID mob, MobOrigin origin) {
        Objects.requireNonNull(mob, "mob");
        origins.put(mob, Objects.requireNonNull(origin, "origin"));
    }

    public MobOrigin originOf(LivingEntity mob) {
        Objects.requireNonNull(mob, "mob");
        return origins.getOrDefault(mob.getUniqueId(), MobOrigin.NATURAL);
    }

    public void forget(UUID mob) {
        origins.remove(Objects.requireNonNull(mob, "mob"));
    }

    public int size() {
        return origins.size();
    }
}
