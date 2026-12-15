package com.uxplima.minions.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class TeleportCooldown {

    private final Map<UUID, Long> lastUsed = new ConcurrentHashMap<>();

    private final LongSupplier clock;

    public TeleportCooldown(LongSupplier clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public static TeleportCooldown onTheWallClock() {
        return new TeleportCooldown(System::currentTimeMillis);
    }

    public long secondsLeft(UUID player, int cooldownSeconds) {
        Objects.requireNonNull(player, "player");
        if (cooldownSeconds <= 0) {
            return 0L;
        }
        Long last = lastUsed.get(player);
        if (last == null) {
            return 0L;
        }
        long elapsed = clock.getAsLong() - last;
        long window = cooldownSeconds * 1000L;
        return elapsed >= window ? 0L : (window - elapsed + 999L) / 1000L;
    }

    public void used(UUID player) {
        Objects.requireNonNull(player, "player");
        lastUsed.put(Objects.requireNonNull(player, "player"), clock.getAsLong());
    }

    public void forget(UUID player) {
        lastUsed.remove(Objects.requireNonNull(player, "player"));
    }
}
