package com.uxplima.minions.adapter.outbound.job;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import com.uxplima.minions.domain.LootEntry;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.stock.StockItem;

final class LootTables {

    private LootTables() {}

    static Optional<StockItem> roll(MinionType type, MinionLevel level) {
        if (!type.hasLootTable()) {
            return Optional.of(new StockItem(level.heldItem(), 1));
        }
        List<LootEntry> allowed = type.drawableLoot();
        if (allowed.isEmpty()) {
            return Optional.empty();
        }
        LootEntry entry = LootEntry.draw(allowed, ThreadLocalRandom.current());
        return Optional.of(new StockItem(entry.material(), entry.roll(ThreadLocalRandom.current())));
    }
}
