package com.uxplima.minions.domain.stock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public record Stock(List<StockItem> items, int capacitySlots, int stackSize) {

    public static final int DEFAULT_STACK_SIZE = 64;

    public Stock {
        Objects.requireNonNull(items, "items");
        items = List.copyOf(items);
        if (capacitySlots < 1) {
            throw new IllegalArgumentException("a minion holds at least one slot, got: " + capacitySlots);
        }
        if (stackSize < 1) {
            throw new IllegalArgumentException("a stack holds at least one item, got: " + stackSize);
        }
    }

    public static Stock empty(int capacitySlots) {
        return new Stock(List.of(), capacitySlots, DEFAULT_STACK_SIZE);
    }

    public Stock inOrder(StockOrder order) {
        Objects.requireNonNull(order, "order");
        List<StockItem> sorted = new ArrayList<>(items);
        sorted.sort(order.comparator());
        return new Stock(sorted, capacitySlots, stackSize);
    }

    public int usedSlots() {
        int used = 0;
        for (StockItem item : items) {
            used += (item.amount() + stackSize - 1) / stackSize;
        }
        return used;
    }

    public int freeItems() {
        return Math.max(0, capacitySlots * stackSize - totalItems());
    }

    public int totalItems() {
        int total = 0;
        for (StockItem item : items) {
            total += item.amount();
        }
        return total;
    }

    public boolean isFull() {
        return freeItems() == 0;
    }

    public int amountOf(String material) {
        Objects.requireNonNull(material, "material");
        String key = material.toUpperCase(Locale.ROOT);
        for (StockItem item : items) {
            if (item.material().equals(key)) {
                return item.amount();
            }
        }
        return 0;
    }

    public StockChange add(String material, int amount) {
        Objects.requireNonNull(material, "material");
        if (amount < 1) {
            throw new IllegalArgumentException("a minion stores at least one item, got: " + amount);
        }
        Map<String, Integer> next = asMap();
        String key = material.toUpperCase(Locale.ROOT);
        next.merge(key, amount, Integer::sum);
        Stock candidate = new Stock(itemsOf(next), capacitySlots, stackSize);
        if (candidate.usedSlots() > capacitySlots) {
            return new StockChange.Full();
        }
        return new StockChange.Stored(candidate);
    }

    public Stock remove(String material, int amount) {
        Objects.requireNonNull(material, "material");
        if (amount < 1) {
            throw new IllegalArgumentException("a minion removes at least one item, got: " + amount);
        }
        Map<String, Integer> next = asMap();
        String key = material.toUpperCase(Locale.ROOT);
        Integer held = next.get(key);
        if (held == null) {
            return this;
        }
        int left = held - amount;
        if (left <= 0) {
            next.remove(key);
        } else {
            next.put(key, left);
        }
        return new Stock(itemsOf(next), capacitySlots, stackSize);
    }

    public Stock resized(int slots) {
        return new Stock(items, slots, stackSize);
    }

    public Stock cleared() {
        return new Stock(List.of(), capacitySlots, stackSize);
    }

    private Map<String, Integer> asMap() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (StockItem item : items) {
            map.put(item.material(), item.amount());
        }
        return map;
    }

    private static List<StockItem> itemsOf(Map<String, Integer> map) {
        List<StockItem> built = new ArrayList<>(map.size());
        map.forEach((material, amount) -> built.add(new StockItem(material, amount)));
        return built;
    }
}
