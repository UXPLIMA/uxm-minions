package com.uxplima.minions.application.catalogue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.upgrade.LevelBlocks;

public final class UpgradeBlocks {

    private final Map<MinionTypeId, Map<Integer, LevelBlocks>> byType;

    public UpgradeBlocks(Map<MinionTypeId, List<LevelBlocks>> blocks) {
        Objects.requireNonNull(blocks, "blocks");
        Map<MinionTypeId, Map<Integer, LevelBlocks>> built = new HashMap<>();
        blocks.forEach((type, levels) -> {
            Map<Integer, LevelBlocks> byLevel = new HashMap<>();
            for (LevelBlocks level : levels) {
                byLevel.put(level.level(), level);
            }
            built.put(type, Map.copyOf(byLevel));
        });
        this.byType = Map.copyOf(built);
    }

    public static UpgradeBlocks empty() {
        return new UpgradeBlocks(Map.of());
    }

    public Optional<LevelBlocks> of(MinionTypeId type, int level) {
        Objects.requireNonNull(type, "type");
        Map<Integer, LevelBlocks> levels = byType.get(type);
        return levels == null ? Optional.empty() : Optional.ofNullable(levels.get(level));
    }
}
