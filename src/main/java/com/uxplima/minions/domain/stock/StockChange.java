package com.uxplima.minions.domain.stock;

public sealed interface StockChange {

    record Stored(Stock stock) implements StockChange {}

    record Full() implements StockChange {}
}
