package com.uxplima.minions.adapter.outbound.job;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.LivingEntity;

import com.uxplima.minions.domain.MinionId;

public final class MinionKills {

    public record Mark(MinionId minion, boolean pays) {

        public Mark {
            Objects.requireNonNull(minion, "minion");
        }
    }

    private final Map<UUID, Mark> struck = new ConcurrentHashMap<>();

    public void mark(LivingEntity mob, MinionId minion, boolean pays) {
        Objects.requireNonNull(mob, "mob");
        Objects.requireNonNull(minion, "minion");
        struck.put(mob.getUniqueId(), new Mark(minion, pays));
    }

    public Optional<Mark> take(UUID mob) {
        Objects.requireNonNull(mob, "mob");
        return Optional.ofNullable(struck.remove(mob));
    }

    public void forget(UUID mob) {
        struck.remove(Objects.requireNonNull(mob, "mob"));
    }

    public int size() {
        return struck.size();
    }
}
