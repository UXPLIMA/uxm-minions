package com.uxplima.minions.adapter.inbound.gui.view;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.minions.domain.MinionId;

public final class MenuSnapshots {

    private final Map<MinionId, MinionSnapshot> held = new ConcurrentHashMap<>();

    private final Set<MinionId> asked = ConcurrentHashMap.newKeySet();

    public void publish(MinionSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        held.put(snapshot.minion().id(), snapshot);
    }

    public Optional<MinionSnapshot> of(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        asked.add(minion);
        return Optional.ofNullable(held.get(minion));
    }

    public Set<MinionId> takeAsked() {
        Set<MinionId> since = Set.copyOf(asked);
        asked.removeAll(since);
        return since;
    }

    public Set<MinionId> holding() {
        return Set.copyOf(held.keySet());
    }

    public void forget(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        held.remove(minion);
        asked.remove(minion);
    }

    public void forgetAll() {
        held.clear();
        asked.clear();
    }
}
