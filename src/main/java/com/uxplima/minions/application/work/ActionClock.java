package com.uxplima.minions.application.work;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.work.ActionTimer;

public final class ActionClock {

    private final Map<MinionId, Long> lastAction = new ConcurrentHashMap<>();

    public long lastActionOf(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return lastAction.getOrDefault(minion, Long.MIN_VALUE);
    }

    public void acted(MinionId minion, long tick) {
        Objects.requireNonNull(minion, "minion");
        lastAction.put(minion, tick);
    }

    public void forget(MinionId minion) {
        lastAction.remove(Objects.requireNonNull(minion, "minion"));
    }

    public boolean isDue(MinionId minion, long nowTick, int intervalTicks) {
        long last = lastActionOf(minion);
        if (last == Long.MIN_VALUE) {
            return true;
        }
        return ActionTimer.isDue(last, nowTick, intervalTicks);
    }
}
