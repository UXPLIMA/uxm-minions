package com.uxplima.minions.domain.upgrade;

import java.util.List;
import java.util.Objects;

public record LevelBlocks(int level, List<Requirement> requirements, List<String> rewards) {

    public LevelBlocks {
        if (level < 1) {
            throw new IllegalArgumentException("a level starts at 1, got: " + level);
        }
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        rewards = List.copyOf(Objects.requireNonNull(rewards, "rewards"));
    }

    public static LevelBlocks free(int level) {
        return new LevelBlocks(level, List.of(), List.of());
    }
}
