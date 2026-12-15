package com.uxplima.minions.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record LevelCurve(List<MinionLevel> levels) {

    public static final int SHIPPED_LEVELS = 10;

    public LevelCurve {
        Objects.requireNonNull(levels, "levels");
        levels = List.copyOf(levels);
        if (levels.isEmpty()) {
            throw new IllegalArgumentException("a curve holds at least one level");
        }
        for (int index = 0; index < levels.size(); index++) {
            MinionLevel level = levels.get(index);
            if (level.level() != index + 1) {
                throw new IllegalArgumentException(
                        "the curve has a gap: expected level " + (index + 1) + ", found " + level.level());
            }
            if (index > 0 && !level.improvesOn(levels.get(index - 1))) {
                throw new IllegalArgumentException("level " + level.level() + " buys nothing over level " + index);
            }
        }
    }

    public int top() {
        return levels.size();
    }

    public MinionLevel at(int level) {
        if (level < 1 || level > levels.size()) {
            throw new IllegalArgumentException("this type has levels 1 to " + levels.size() + ", asked for: " + level);
        }
        return levels.get(level - 1);
    }

    public Optional<MinionLevel> next(int level) {
        if (level < 1 || level > levels.size()) {
            throw new IllegalArgumentException("this type has levels 1 to " + levels.size() + ", asked for: " + level);
        }
        return level == levels.size() ? Optional.empty() : Optional.of(levels.get(level));
    }

    public boolean holds(int level) {
        return level >= 1 && level <= levels.size();
    }

    public List<MinionLevel> all() {
        return new ArrayList<>(levels);
    }
}
