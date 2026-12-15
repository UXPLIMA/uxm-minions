package com.uxplima.minions.application.port;

import java.util.Map;

import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.stock.CollectFilter;
import com.uxplima.minions.domain.stock.Stock;

public interface StockRepository {

    Stock stockOf(MinionId minion, int capacitySlots);

    void save(MinionId minion, Stock stock);

    CollectFilter filterOf(MinionId minion);

    void saveFilter(MinionId minion, CollectFilter filter);

    Map<MinionId, Integer> usedSlots();
}
