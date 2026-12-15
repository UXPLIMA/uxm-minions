package com.uxplima.minions.adapter.outbound.job;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.application.sell.SellStock;
import com.uxplima.minions.application.work.FuelPolicy;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.economy.EconomyLoops;
import com.uxplima.minions.domain.economy.LoopSwitches;
import com.uxplima.minions.domain.fuel.FuelTier;
import com.uxplima.minions.domain.stock.Stock;
import com.uxplima.minions.domain.stock.StockItem;

public final class SupportJob {

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final StockRepository stocks;

    private final SellStock seller;

    private final Supplier<FuelPolicy> fuel;

    private final Supplier<LoopSwitches> loops;

    public SupportJob(
            MinionRepository minions,
            Supplier<MinionTypes> types,
            StockRepository stocks,
            SellStock seller,
            Supplier<FuelPolicy> fuel,
            Supplier<LoopSwitches> loops) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.stocks = Objects.requireNonNull(stocks, "stocks");
        this.seller = Objects.requireNonNull(seller, "seller");
        this.fuel = Objects.requireNonNull(fuel, "fuel");
        this.loops = Objects.requireNonNull(loops, "loops");
    }

    JobRunner.Yield feed(Minion feeder, MinionLevel level) {
        FuelPolicy policy = fuel.get();
        if (!policy.enabled()) {
            return JobRunner.Yield.blocked("fuel-off");
        }
        Stock held = stocks.stockOf(feeder.id(), level.storageSlots());
        Optional<StockItem> burnable = held.items().stream()
                .filter(item -> policy.tierFor(item.material()).isPresent())
                .findFirst();
        if (burnable.isEmpty()) {
            return JobRunner.Yield.blocked("no-fuel-to-give");
        }
        FuelTier tier = policy.tierFor(burnable.get().material()).orElseThrow();

        for (Minion neighbour : minions.inChunk(feeder.chunk())) {
            if (!wantsFeeding(feeder, neighbour, level)) {
                continue;
            }
            stocks.save(feeder.id(), held.remove(tier.item(), 1));
            minions.save(neighbour.fuelled(policy.charge(tier)));
            return JobRunner.Yield.of(List.of());
        }
        return JobRunner.Yield.blocked("nobody-to-feed");
    }

    private boolean wantsFeeding(Minion feeder, Minion neighbour, MinionLevel level) {
        if (!neighbour.fuel().isEmpty()) {
            return false;
        }
        if (feeder.position().distanceTo(neighbour.position()) > level.range()) {
            return false;
        }
        Optional<MinionType> type = types.get().byId(neighbour.type());
        return type.isPresent()
                && EconomyLoops.mayFeed(feeder.id(), neighbour.id(), type.get().job(), loops.get());
    }

    JobRunner.Yield sell(Minion minion) {
        return switch (seller.sell(minion)) {
            case SellStock.Result.Sold ignored -> JobRunner.Yield.of(List.of());
            case SellStock.Result.NothingToSell ignored -> JobRunner.Yield.blocked("nothing-to-sell");
            case SellStock.Result.NoPrice ignored -> JobRunner.Yield.blocked("no-price");
            case SellStock.Result.NoPriceSource ignored -> JobRunner.Yield.blocked("no-price-source");
            case SellStock.Result.NotPaid ignored -> JobRunner.Yield.blocked("not-paid");
            case SellStock.Result.Unknown ignored -> JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO);
        };
    }
}
