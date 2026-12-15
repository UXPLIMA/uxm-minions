package com.uxplima.minions.application.output;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.application.port.Containers;
import com.uxplima.minions.application.port.Ledger;
import com.uxplima.minions.application.port.OutputSink;
import com.uxplima.minions.application.port.Permissions;
import com.uxplima.minions.application.port.Prices;
import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Destination;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.stock.CollectFilter;
import com.uxplima.minions.domain.stock.Stock;
import com.uxplima.minions.domain.stock.StockChange;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.minions.domain.work.WorkDecision;

public final class Destinations implements OutputSink {

    public record Rule(boolean enabled, String permission) {

        public Rule {
            Objects.requireNonNull(permission, "permission");
        }
    }

    @FunctionalInterface
    public interface Rules {
        Rule of(Destination destination);
    }

    private final StockRepository stocks;

    private final Containers containers;

    private final Permissions permissions;

    private final Prices prices;

    private final Proceeds proceeds;

    private final Ledger ledger;

    private final Rules rules;

    private final java.util.function.IntSupplier chestDistance;

    public Destinations(
            StockRepository stocks,
            Containers containers,
            Permissions permissions,
            Prices prices,
            Proceeds proceeds,
            Ledger ledger,
            Rules rules,
            java.util.function.IntSupplier chestDistance) {
        this.stocks = Objects.requireNonNull(stocks, "stocks");
        this.containers = Objects.requireNonNull(containers, "containers");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.prices = Objects.requireNonNull(prices, "prices");
        this.proceeds = Objects.requireNonNull(proceeds, "proceeds");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.chestDistance = Objects.requireNonNull(chestDistance, "chestDistance");
    }

    @Override
    public boolean hasRoom(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        if (!allowed(minion)) {
            return false;
        }
        return switch (minion.destination()) {
            case INTERNAL -> !stocks.stockOf(minion.id(), level.storageSlots()).isFull();
            case SELL -> prices.available() && proceeds.available();
            case CHEST -> linkedContainer(minion).isPresent();
        };
    }

    @Override
    public WorkDecision whyNoRoom(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        if (!allowed(minion)) {
            return WorkDecision.DESTINATION_NOT_ALLOWED;
        }
        if (minion.destination() == Destination.SELL) {
            if (!prices.available()) {
                return WorkDecision.SELL_NO_PRICES;
            }
            if (!proceeds.available()) {
                return WorkDecision.SELL_NO_PAYOUT;
            }
        }
        return WorkDecision.OUTPUT_FULL;
    }

    @Override
    public Outcome deliver(Minion minion, MinionLevel level, List<StockItem> items) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(items, "items");
        if (items.isEmpty()) {
            return Outcome.DELIVERED;
        }
        if (!allowed(minion)) {
            return Outcome.UNAVAILABLE;
        }
        return switch (minion.destination()) {
            case INTERNAL -> toStock(minion, level, items);
            case SELL -> toSale(minion, level, items);
            case CHEST -> toContainer(minion, items);
        };
    }

    private Outcome toStock(Minion minion, MinionLevel level, List<StockItem> items) {
        CollectFilter filter = stocks.filterOf(minion.id());
        Stock stock = stocks.stockOf(minion.id(), level.storageSlots());
        List<StockItem> wanted = accepted(filter, items);
        if (wanted.isEmpty()) {
            return Outcome.DELIVERED;
        }
        Stock next = stock;
        for (StockItem item : wanted) {
            StockChange change = next.add(item.material(), item.amount());
            if (change instanceof StockChange.Full) {
                return Outcome.FULL;
            }
            next = ((StockChange.Stored) change).stock();
        }
        stocks.save(minion.id(), next);
        return Outcome.DELIVERED;
    }

    private Outcome toSale(Minion minion, MinionLevel level, List<StockItem> items) {
        if (!prices.available() || !proceeds.available()) {
            return Outcome.UNAVAILABLE;
        }
        double gross = 0.0;
        List<StockItem> unpriced = new ArrayList<>();
        for (StockItem item : items) {
            Optional<Double> unit = prices.unitPrice(item.material());
            if (unit.isEmpty()) {
                unpriced.add(item);
                continue;
            }
            gross += unit.get() * item.amount();
        }
        if (gross > 0) {
            double payout = level.payoutFor(gross);
            if (!proceeds.credit(minion.id(), minion.owner(), payout)) {
                return Outcome.UNAVAILABLE;
            }
            ledger.paid(minion.id(), minion.owner(), payout);
        }
        return unpriced.isEmpty() ? Outcome.DELIVERED : toStock(minion, level, unpriced);
    }

    private Outcome toContainer(Minion minion, List<StockItem> items) {
        Optional<BlockPosition> where = linkedContainer(minion);
        if (where.isEmpty()) {
            return Outcome.UNAVAILABLE;
        }
        if (!containers.hasRoom(where.get(), items)) {
            return Outcome.FULL;
        }
        return containers.deposit(where.get(), items) ? Outcome.DELIVERED : Outcome.FULL;
    }

    private Optional<BlockPosition> linkedContainer(Minion minion) {
        Optional<BlockPosition> linked = minion.linkedContainer();
        if (linked.isEmpty()) {
            return Optional.empty();
        }
        BlockPosition where = linked.get();
        if (!where.world().equals(minion.position().world())) {
            return Optional.empty();
        }
        if (minion.position().distanceTo(where) > chestDistance.getAsInt()) {
            return Optional.empty();
        }
        return containers.isContainer(where) ? linked : Optional.empty();
    }

    private boolean allowed(Minion minion) {
        Rule rule = rules.of(minion.destination());
        if (!rule.enabled()) {
            return false;
        }
        return rule.permission().isBlank() || permissions.has(minion.owner(), rule.permission());
    }

    private static List<StockItem> accepted(CollectFilter filter, List<StockItem> items) {
        List<StockItem> wanted = new ArrayList<>(items.size());
        for (StockItem item : items) {
            if (filter.accepts(item.material())) {
                wanted.add(item);
            }
        }
        return wanted;
    }
}
