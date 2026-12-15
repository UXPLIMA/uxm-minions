package com.uxplima.minions.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class OwnerFacts {

    private final Map<UUID, OwnerSnapshot> held = new ConcurrentHashMap<>();

    private final Set<UUID> asked = ConcurrentHashMap.newKeySet();

    public void publish(UUID owner, OwnerSnapshot facts) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(facts, "facts");
        held.put(owner, facts);
    }

    public Optional<OwnerSnapshot> of(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        asked.add(owner);
        return Optional.ofNullable(held.get(owner));
    }

    public Set<UUID> takeAsked() {
        Set<UUID> since = Set.copyOf(asked);
        asked.removeAll(since);
        return since;
    }

    public Set<UUID> holding() {
        return Set.copyOf(held.keySet());
    }

    public void forget(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        held.remove(owner);
        asked.remove(owner);
    }

    public void forgetAll() {
        held.clear();
        asked.clear();
    }
}
