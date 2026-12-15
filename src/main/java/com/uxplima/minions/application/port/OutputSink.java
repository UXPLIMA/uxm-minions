package com.uxplima.minions.application.port;

import java.util.List;

import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.minions.domain.work.WorkDecision;

public interface OutputSink {

    enum Outcome {
        DELIVERED,
        FULL,
        UNAVAILABLE
    }

    boolean hasRoom(Minion minion, MinionLevel level);

    default WorkDecision whyNoRoom(Minion minion, MinionLevel level) {
        return WorkDecision.OUTPUT_FULL;
    }

    Outcome deliver(Minion minion, MinionLevel level, List<StockItem> items);
}
