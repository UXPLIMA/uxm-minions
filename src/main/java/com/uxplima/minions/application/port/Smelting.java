package com.uxplima.minions.application.port;

import java.util.List;

import com.uxplima.minions.domain.stock.StockItem;

public interface Smelting {

    Smelting RAW = raw -> raw;

    List<StockItem> cook(List<StockItem> raw);
}
