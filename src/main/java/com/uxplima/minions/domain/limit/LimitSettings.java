package com.uxplima.minions.domain.limit;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.minions.domain.MinionTypeId;

public record LimitSettings(
        int perScope,
        Map<MinionTypeId, Integer> perType,
        int perChunk,
        boolean worldsAreWhitelist,
        Set<String> worlds) {

    public LimitSettings {
        if (perScope < 1) {
            throw new IllegalArgumentException("the total limit is at least 1, got: " + perScope);
        }
        perType = Map.copyOf(Objects.requireNonNull(perType, "perType"));
        if (perChunk < 1) {
            throw new IllegalArgumentException("the chunk density cap is at least 1, got: " + perChunk);
        }
        Objects.requireNonNull(worlds, "worlds");
        worlds = Set.copyOf(
                worlds.stream().map(name -> name.toLowerCase(Locale.ROOT)).toList());
    }

    public int limitOf(MinionTypeId type) {
        Objects.requireNonNull(type, "type");
        Integer own = perType.get(type);
        return own == null ? perScope : own;
    }

    public boolean allowsWorld(String world) {
        Objects.requireNonNull(world, "world");
        boolean listed = worlds.contains(world.toLowerCase(Locale.ROOT));
        return worldsAreWhitelist == listed;
    }
}
