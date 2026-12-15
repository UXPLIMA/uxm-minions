package com.uxplima.minions.adapter.inbound.gui.view;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.minions.domain.stock.StockOrder;

public final class StorageModes {

    public enum Mode {
        TAKE_ONE("take-one"),
        TAKE_STACK("take-stack"),
        COLLECT("collect");

        private final String id;

        Mode(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        Mode next() {
            return switch (this) {
                case TAKE_ONE -> TAKE_STACK;
                case TAKE_STACK -> COLLECT;
                case COLLECT -> TAKE_ONE;
            };
        }
    }

    private final Map<UUID, Mode> modes = new ConcurrentHashMap<>();

    private final Map<UUID, StockOrder> orders = new ConcurrentHashMap<>();

    public Mode of(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return modes.getOrDefault(viewer, Mode.TAKE_ONE);
    }

    public void next(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        modes.compute(viewer, (who, mode) -> mode == null ? Mode.TAKE_ONE.next() : mode.next());
    }

    public StockOrder orderOf(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return orders.getOrDefault(viewer, StockOrder.MATERIAL);
    }

    public void nextOrder(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        orders.compute(viewer, (who, order) -> order == null ? StockOrder.MATERIAL.next() : order.next());
    }

    public void orderBy(UUID viewer, StockOrder order) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(order, "order");
        orders.put(viewer, order);
    }

    public void forget(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        modes.remove(viewer);
        orders.remove(viewer);
    }
}
