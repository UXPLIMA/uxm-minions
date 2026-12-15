package com.uxplima.minions.application.port;

import java.util.List;
import java.util.Objects;

import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.stock.StockItem;

public interface JobRunner {

    record Yield(List<StockItem> produced, boolean blocked, String reason) {

        public Yield {
            produced = List.copyOf(Objects.requireNonNull(produced, "produced"));
            Objects.requireNonNull(reason, "reason");
        }

        public static Yield blocked(String reason) {
            return new Yield(List.of(), true, reason);
        }

        public static Yield of(List<StockItem> items) {
            return new Yield(items, false, "");
        }
    }

    Yield onTheBlock(Minion minion, MinionType type, MinionLevel level);

    Yield onTheLane(Minion minion, MinionType type, MinionLevel level);
}
