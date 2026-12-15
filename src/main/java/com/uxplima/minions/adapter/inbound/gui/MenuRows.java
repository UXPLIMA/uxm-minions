package com.uxplima.minions.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.minions.adapter.inbound.gui.view.StorageModes;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.catalogue.UpgradeBlocks;
import com.uxplima.minions.application.port.LevelPayment;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.application.port.TrustList;
import com.uxplima.minions.application.work.FuelPolicy;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.skin.Skins;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.minions.domain.stock.StockOrder;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class MenuRows {

    private final MinionRepository minions;

    private final StockRepository stocks;

    private final TrustList trust;

    private final Supplier<MinionTypes> types;

    private final Supplier<UpgradeBlocks> blocks;

    private final Supplier<FuelPolicy> fuel;

    private final Supplier<Skins> skins;

    private final LevelPayment payment;

    private final MenuSweep sweep;

    private final StorageModes modes;

    public MenuRows(
            MenuBindings bindings,
            MinionRepository minions,
            StockRepository stocks,
            TrustList trust,
            Supplier<MinionTypes> types,
            Supplier<UpgradeBlocks> blocks,
            Supplier<FuelPolicy> fuel,
            Supplier<Skins> skins,
            LevelPayment payment,
            MenuSweep sweep,
            StorageModes modes) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.stocks = Objects.requireNonNull(stocks, "stocks");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.types = Objects.requireNonNull(types, "types");
        this.blocks = Objects.requireNonNull(blocks, "blocks");
        this.fuel = Objects.requireNonNull(fuel, "fuel");
        this.skins = Objects.requireNonNull(skins, "skins");
        this.payment = Objects.requireNonNull(payment, "payment");
        this.sweep = Objects.requireNonNull(sweep, "sweep");
        this.modes = Objects.requireNonNull(modes, "modes");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("minions:owned", context -> owned(context.viewer().getUniqueId()));
        bindings.list("minions:of-player", context -> owned(context.subject(UUID.class)));
        bindings.list("minions:stored", context -> stored(context.viewer().getUniqueId()));
        bindings.list("minions:stock", this::stockRows);
        bindings.list("minions:requirements", this::requirementRows);
        bindings.list("minions:fuel-tiers", context -> this.fuel.get().tiers().tiers());
        bindings.list("minions:skins", context -> this.skins.get().all());
        bindings.list("minions:types", context -> this.types.get().all());
        bindings.list("minions:trusted", this::trustRows);
    }

    private List<Minion> stored(UUID owner) {
        List<Minion> rows = minions.storedOf(owner);
        sweep.publishAll(rows);
        return rows;
    }

    private List<Minion> owned(UUID owner) {
        List<Minion> rows = minions.ownedBy(owner);
        sweep.publishAll(rows);
        return rows;
    }

    private List<StockItem> stockRows(MenuContext context) {
        StockOrder order = modes.orderOf(context.viewer().getUniqueId());
        return minionOf(context)
                .map(minion -> stocks.stockOf(minion.id(), capacityOf(minion))
                        .inOrder(order)
                        .items())
                .orElseGet(List::of);
    }

    private List<String> requirementRows(MenuContext context) {
        return minionOf(context)
                .flatMap(minion -> blocks.get()
                        .of(minion.type(), minion.level() + 1)
                        .map(block -> payment.describe(minion, block)))
                .orElseGet(List::of);
    }

    private List<UUID> trustRows(MenuContext context) {
        return minionOf(context).map(minion -> trust.trustedOn(minion.id())).orElseGet(List::of);
    }

    private Optional<Minion> minionOf(MenuContext context) {
        Optional<Minion> row = context.entry().filter(Minion.class::isInstance).map(Minion.class::cast);
        return row.isPresent() ? row : minions.byId(context.subject(MinionId.class));
    }

    private int capacityOf(Minion minion) {
        return types.get()
                .byId(minion.type())
                .map(type -> type.levels()
                        .at(Math.min(minion.level(), type.levels().top()))
                        .storageSlots())
                .orElse(1);
    }
}
