package com.uxplima.minions.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.minions.adapter.inbound.gui.view.StorageModes;
import com.uxplima.minions.adapter.outbound.render.MinionHolograms;
import com.uxplima.minions.adapter.outbound.render.PacketMinionView;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.ChunkGate;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.ChunkKey;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class MinionViewListener implements Listener {

    private final MinionRepository minions;

    private final StorageModes modes;

    private final Scheduler scheduler;

    private final ChunkGate chunks;

    private final PacketMinionView view;

    private final org.bukkit.Server server;

    private final IntSupplier viewDistance;

    private final MinionHolograms holograms;

    private final StockRepository stocks;

    private final Supplier<MinionTypes> types;

    private final StandingBlocks standing;

    public MinionViewListener(
            MinionRepository minions,
            ChunkGate chunks,
            PacketMinionView view,
            org.bukkit.Server server,
            IntSupplier viewDistance,
            MinionHolograms holograms,
            StockRepository stocks,
            Supplier<MinionTypes> types,
            StandingBlocks standing,
            StorageModes modes,
            Scheduler scheduler) {
        this.minions = Objects.requireNonNull(minions, "minions");
        this.modes = Objects.requireNonNull(modes, "modes");
        this.chunks = Objects.requireNonNull(chunks, "chunks");
        this.view = Objects.requireNonNull(view, "view");
        this.server = Objects.requireNonNull(server, "server");
        this.viewDistance = Objects.requireNonNull(viewDistance, "viewDistance");
        this.holograms = Objects.requireNonNull(holograms, "holograms");
        this.stocks = Objects.requireNonNull(stocks, "stocks");
        this.types = Objects.requireNonNull(types, "types");
        this.standing = Objects.requireNonNull(standing, "standing");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void sweep() {
        Set<ChunkKey> loaded = new LinkedHashSet<>();
        for (ChunkKey chunk : minions.occupiedChunks()) {
            if (chunks.isLoaded(chunk)) {
                loaded.add(chunk);
            }
        }
        Map<MinionId, Integer> used = stocks.usedSlots();
        Set<MinionId> drawn = new LinkedHashSet<>();
        List<Minion> standingHere = new ArrayList<>();
        for (ChunkKey chunk : loaded) {
            List<BlockPosition> blocks = new ArrayList<>();
            for (Minion minion : minions.inChunk(chunk)) {
                drawn.add(minion.id());
                blocks.add(minion.position());
                standingHere.add(minion);
                holograms.update(minion, used.getOrDefault(minion.id(), 0), capacityOf(minion));
            }
            standing.refill(chunk, blocks);
        }
        forgetTheRest(drawn);
        decideWhoSeesThem(List.copyOf(standingHere));
    }

    private void decideWhoSeesThem(List<Minion> here) {
        if (here.isEmpty()) {
            return;
        }
        int distance = viewDistance.getAsInt();
        scheduler.global(() -> {
            for (Player player : server.getOnlinePlayers()) {
                scheduler.entity(player, () -> reconcile(player, here, distance));
            }
        });
    }

    private void reconcile(Player player, List<Minion> here, int distance) {
        for (Minion minion : here) {
            boolean near = near(player, minion, distance);
            boolean shown = view.isShownTo(minion.id(), player.getUniqueId());
            if (near && !shown) {
                view.show(minion, player.getUniqueId());
            } else if (!near && shown) {
                view.hide(minion.id(), player.getUniqueId());
            }
        }
    }

    private void forgetTheRest(Set<MinionId> drawn) {
        for (MinionId minion : holograms.drawn()) {
            if (!drawn.contains(minion)) {
                holograms.forget(minion);
            }
        }
    }

    private int capacityOf(Minion minion) {
        return types.get()
                .byId(minion.type())
                .map(type -> type.levels()
                        .at(Math.min(minion.level(), type.levels().top()))
                        .storageSlots())
                .orElse(0);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        view.forgetViewer(event.getPlayer().getUniqueId());
        modes.forget(event.getPlayer().getUniqueId());
    }

    private static boolean near(Player player, Minion minion, int distance) {
        Location standing = player.getLocation();
        if (standing == null
                || !player.getWorld().getName().equals(minion.position().world())) {
            return false;
        }
        int dx = Math.abs(standing.getBlockX() - minion.position().x());
        int dz = Math.abs(standing.getBlockZ() - minion.position().z());
        return Math.max(dx, dz) <= distance;
    }
}
