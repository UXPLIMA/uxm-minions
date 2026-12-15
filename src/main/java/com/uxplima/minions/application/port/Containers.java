package com.uxplima.minions.application.port;

import java.util.List;

import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.stock.StockItem;

public interface Containers {

    boolean isContainer(BlockPosition position);

    boolean deposit(BlockPosition position, List<StockItem> items);

    boolean hasRoom(BlockPosition position, List<StockItem> items);
}
