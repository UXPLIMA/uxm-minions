package com.uxplima.minions.adapter.inbound.gui.view;

import java.util.Objects;

import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.stock.CollectFilter;
import com.uxplima.minions.domain.stock.Stock;

public record MinionSnapshot(
        Minion minion, Stock stock, CollectFilter filter, double banked, double earnings, int toolLeft) {

    public static final int NO_TOOL = -1;

    public MinionSnapshot {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(stock, "stock");
        Objects.requireNonNull(filter, "filter");
    }

    public boolean wearsATool() {
        return toolLeft != NO_TOOL;
    }
}
