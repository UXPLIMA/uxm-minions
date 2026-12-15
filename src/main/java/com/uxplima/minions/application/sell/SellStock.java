package com.uxplima.minions.application.sell;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.output.Proceeds;
import com.uxplima.minions.application.port.Ledger;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.Prices;
import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.application.port.Transactions;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.stock.Stock;
import com.uxplima.minions.domain.stock.StockItem;

public final class SellStock {

    public sealed interface Result {

        record Sold(double paid, int items, List<String> unpriced) implements Result {}

        record NothingToSell() implements Result {}

        record NoPrice(List<String> unpriced) implements Result {}

        record NoPriceSource() implements Result {}

        record NotPaid() implements Result {}

        record Unknown() implements Result {}
    }

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final StockRepository stocks;

    private final Prices prices;

    private final Proceeds proceeds;

    private final Ledger ledger;

    private final Transactions transactions;

    public SellStock(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            StockRepository stocks,
            Prices prices,
            Proceeds proceeds,
            Ledger ledger,
            Transactions transactions) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.stocks = Objects.requireNonNull(stocks, "stocks");
        this.prices = Objects.requireNonNull(prices, "prices");
        this.proceeds = Objects.requireNonNull(proceeds, "proceeds");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    public Result sell(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        Optional<MinionType> type = types.get().byId(minion.type());
        if (type.isEmpty()) {
            return new Result.Unknown();
        }
        MinionLevel level = type.get()
                .levels()
                .at(Math.min(minion.level(), type.get().levels().top()));
        Stock stock = stocks.stockOf(minion.id(), level.storageSlots());
        if (stock.items().isEmpty()) {
            return new Result.NothingToSell();
        }
        if (!prices.available()) {
            return new Result.NoPriceSource();
        }

        Priced quoted = priceOf(stock, type.get());
        if (quoted.items().isEmpty()) {
            return quoted.unpriced().isEmpty()
                    ? new Result.NothingToSell()
                    : new Result.NoPrice(List.copyOf(quoted.unpriced()));
        }

        if (!proceeds.available()) {
            return new Result.NotPaid();
        }
        return payAndRemove(minion, stock, quoted, level.payoutFor(quoted.gross()));
    }

    private Result payAndRemove(Minion minion, Stock stock, Priced quoted, double payout) {
        return transactions.inOne(() -> {
            if (!proceeds.credit(minion.id(), minion.owner(), payout)) {
                return new Result.NotPaid();
            }
            Stock left = stock;
            int sold = 0;
            for (StockItem item : quoted.items()) {
                left = left.remove(item.material(), item.amount());
                sold += item.amount();
            }
            stocks.save(minion.id(), left);
            minions.save(minion);
            ledger.paid(minion.id(), minion.owner(), payout);
            return new Result.Sold(payout, sold, List.copyOf(quoted.unpriced()));
        });
    }

    private record Priced(List<StockItem> items, List<String> unpriced, double gross) {}

    private Priced priceOf(Stock stock, MinionType type) {
        List<StockItem> priced = new ArrayList<>();
        List<String> unpriced = new ArrayList<>();
        double gross = 0.0;
        for (StockItem item : stock.items()) {
            if (!type.targets(item.material())) {
                continue;
            }
            Optional<Double> unit = prices.unitPrice(item.material());
            if (unit.isEmpty()) {
                unpriced.add(item.material());
                continue;
            }
            priced.add(item);
            gross += unit.get() * item.amount();
        }
        return new Priced(priced, unpriced, gross);
    }
}
