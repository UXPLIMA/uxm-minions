package com.uxplima.minions.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import com.uxplima.minions.adapter.inbound.gui.view.MenuSnapshots;
import com.uxplima.minions.adapter.inbound.gui.view.MinionSnapshot;
import com.uxplima.minions.adapter.outbound.store.SqlLedger;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.Bank;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.application.port.WorkQueue;
import com.uxplima.minions.application.work.ToolPolicy;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionLevel;
import org.jspecify.annotations.Nullable;

public final class MenuSweep {

    private final WorkQueue queue;

    private final MenuSnapshots snapshots;

    private final MinionRepository minions;

    private final StockRepository stocks;

    private final Bank bank;

    private final SqlLedger ledger;

    private final ToolPolicy tools;

    private final Supplier<MinionTypes> types;

    public MenuSweep(
            WorkQueue queue,
            MenuSnapshots snapshots,
            MinionRepository minions,
            StockRepository stocks,
            Bank bank,
            SqlLedger ledger,
            ToolPolicy tools,
            Supplier<MinionTypes> types) {
        this.queue = Objects.requireNonNull(queue, "queue");
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.stocks = Objects.requireNonNull(stocks, "stocks");
        this.bank = Objects.requireNonNull(bank, "bank");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.tools = Objects.requireNonNull(tools, "tools");
        this.types = Objects.requireNonNull(types, "types");
    }

    public void sweep() {
        Set<MinionId> asked = snapshots.takeAsked();
        for (MinionId holding : snapshots.holding()) {
            if (!asked.contains(holding)) {
                snapshots.forget(holding);
            }
        }
        for (MinionId wanted : asked) {
            publish(wanted);
        }
    }

    public void before(@Nullable Object subject, Runnable open) {
        Objects.requireNonNull(open, "open");
        queue.async(() -> {
            if (subject instanceof MinionId minion) {
                publish(minion);
            }
            open.run();
        });
    }

    public void publishAll(List<Minion> rows) {
        Objects.requireNonNull(rows, "rows");
        for (Minion minion : rows) {
            snapshots.publish(read(minion));
        }
    }

    private void publish(MinionId minion) {
        Optional<Minion> row = minions.byId(minion);
        if (row.isEmpty()) {
            snapshots.forget(minion);
            return;
        }
        snapshots.publish(read(row.get()));
    }

    private MinionSnapshot read(Minion minion) {
        Optional<MinionLevel> level = levelOf(minion);
        return new MinionSnapshot(
                minion,
                stocks.stockOf(minion.id(), level.map(MinionLevel::storageSlots).orElse(1)),
                stocks.filterOf(minion.id()),
                bank.balanceOf(minion.id()),
                ledger.totalPaidBy(minion.id()),
                level.map(found -> toolLeftOf(minion, found)).orElse(MinionSnapshot.NO_TOOL));
    }

    private int toolLeftOf(Minion minion, MinionLevel level) {
        int max = tools.maxDurabilityOf(level);
        return max <= 0 ? MinionSnapshot.NO_TOOL : Math.max(0, max - tools.usedBy(minion, level));
    }

    private Optional<MinionLevel> levelOf(Minion minion) {
        return types.get()
                .byId(minion.type())
                .map(type ->
                        type.levels().at(Math.min(minion.level(), type.levels().top())));
    }
}
