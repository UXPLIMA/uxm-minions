package com.uxplima.minions.adapter.outbound.job;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

import com.uxplima.minions.adapter.outbound.claim.ClaimFence;
import com.uxplima.minions.adapter.outbound.render.MinionHolograms;
import com.uxplima.minions.api.event.AsyncMinionActedEvent;
import com.uxplima.minions.api.event.AsyncMinionActionEvent;
import com.uxplima.minions.api.event.MinionActedEvent;
import com.uxplima.minions.api.event.MinionActionEvent;
import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.application.port.MinionView;
import com.uxplima.minions.application.port.Smelting;
import com.uxplima.minions.application.port.WorkArea;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.stock.StockItem;
import org.jspecify.annotations.Nullable;

public final class BukkitJobRunner implements JobRunner {

    static final String NOTHING_TO_DO = "nothing-to-do";

    static final String GROWING = "growing";

    static final String TREE_GROWING = "tree-growing";

    static final String WRONG_LANE = "wrong-lane";

    public static final String NO_SUCH_JOB = "no-such-job";

    private final Server server;

    private final MinionView view;

    private final SpawnerJob spawners;

    private final MobJob mobs;

    private final SupportJob support;

    private final MinionHolograms holograms;

    private final Supplier<Smelting> smelting;

    private final ClaimFence claimFence;

    private final HeldTool held;

    private final CustomJob custom;

    private final HealJob healers;

    @FunctionalInterface
    public interface CustomJob {

        JobRunner.Yield perform(Minion minion, MinionType type, MinionLevel level);
    }

    @FunctionalInterface
    public interface HeldTool {

        @Nullable ItemStack of(Minion minion, MinionLevel level);
    }

    public BukkitJobRunner(
            Server server,
            MinionView view,
            SpawnerJob spawners,
            MobJob mobs,
            SupportJob support,
            MinionHolograms holograms,
            Supplier<Smelting> smelting,
            ClaimFence claimFence,
            HeldTool held,
            CustomJob custom,
            HealJob healers) {
        this.server = Objects.requireNonNull(server, "server");
        this.view = Objects.requireNonNull(view, "view");
        this.spawners = Objects.requireNonNull(spawners, "spawners");
        this.mobs = Objects.requireNonNull(mobs, "mobs");
        this.support = Objects.requireNonNull(support, "support");
        this.holograms = Objects.requireNonNull(holograms, "holograms");
        this.smelting = Objects.requireNonNull(smelting, "smelting");
        this.claimFence = Objects.requireNonNull(claimFence, "claimFence");
        this.held = Objects.requireNonNull(held, "held");
        this.custom = Objects.requireNonNull(custom, "custom");
        this.healers = Objects.requireNonNull(healers, "healers");
    }

    public BukkitJobRunner(
            Server server,
            MinionView view,
            SpawnerJob spawners,
            MobJob mobs,
            SupportJob support,
            MinionHolograms holograms,
            Supplier<Smelting> smelting,
            ClaimFence claimFence,
            HealJob healers) {
        this(
                server,
                view,
                spawners,
                mobs,
                support,
                holograms,
                smelting,
                claimFence,
                (minion, level) -> toolOf(level),
                (minion, type, level) -> Yield.blocked(NO_SUCH_JOB),
                healers);
    }

    @Override
    public Yield onTheBlock(Minion minion, MinionType type, MinionLevel level) {
        Location where = beforeActing(minion, type, level, true);
        if (where == null) {
            return Yield.blocked(type.job().touchesWorld() ? NOTHING_TO_DO : WRONG_LANE);
        }
        WorkArea area = claimFence.around(minion);
        World world = Objects.requireNonNull(where.getWorld(), "world");
        return settle(minion, type, level, where, worldJob(world, minion, type, level, area));
    }

    @Override
    public Yield onTheLane(Minion minion, MinionType type, MinionLevel level) {
        Location where = beforeActing(minion, type, level, false);
        if (where == null) {
            return Yield.blocked(type.job().touchesWorld() ? WRONG_LANE : NOTHING_TO_DO);
        }
        return settle(minion, type, level, where, rowJob(minion, type, level));
    }

    private @org.jspecify.annotations.Nullable Location beforeActing(
            Minion minion, MinionType type, MinionLevel level, boolean onTheBlock) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(level, "level");
        if (type.job().touchesWorld() != onTheBlock) {
            return null;
        }
        World world = server.getWorld(minion.position().world());
        if (world == null) {
            return null;
        }
        Location where = standingAt(world, minion);
        return cancelled(minion, type, level, where) ? null : where;
    }

    private Yield settle(Minion minion, MinionType type, MinionLevel level, Location where, Yield yield) {
        Yield answer = yield;
        if (!answer.blocked() && level.smelts() && !answer.produced().isEmpty()) {
            answer = Yield.of(smelting.get().cook(answer.produced()));
        }
        if (!answer.blocked()) {
            shownAndSaid(minion, type, level, where, answer);
        }
        return answer;
    }

    private static Location standingAt(World world, Minion minion) {
        return new Location(
                world,
                minion.position().x(),
                minion.position().y(),
                minion.position().z());
    }

    private Yield worldJob(World world, Minion minion, MinionType type, MinionLevel level, WorkArea area) {
        return switch (type.job()) {
            case MINER -> BlockJobs.mine(world, minion, type, level, area, held.of(minion, level));
            case LUMBERJACK -> BlockJobs.chop(world, minion, type, level, area, held.of(minion, level));
            case FARMER -> BlockJobs.harvest(world, minion, type, level, area, held.of(minion, level));
            case FISHER -> BlockJobs.fish(world, minion, type, level, area);
            case COLLECTOR -> mobs.sweep(world, minion, type, level, area);
            case SLAYER -> mobs.slay(world, minion, type, level, area);
            case SPAWNER -> spawners.drive(world, minion, level, area);
            case HEALER -> healers.heal(world, minion, type, level, area);
            case CUSTOM -> custom.perform(minion, type, level);
            case FEEDER, SELLER -> Yield.blocked(WRONG_LANE);
        };
    }

    private Yield rowJob(Minion minion, MinionType type, MinionLevel level) {
        return switch (type.job()) {
            case FEEDER -> support.feed(minion, level);
            case SELLER -> support.sell(minion);
            case MINER, LUMBERJACK, FARMER, FISHER, COLLECTOR, SLAYER, SPAWNER, HEALER, CUSTOM ->
                Yield.blocked(WRONG_LANE);
        };
    }

    private void shownAndSaid(Minion minion, MinionType type, MinionLevel level, Location where, Yield yield) {
        view.animate(minion.id());
        holograms.speak(minion.id());
        announce(minion, type, level, where, yield.produced());
    }

    private boolean cancelled(Minion minion, MinionType type, MinionLevel level, Location where) {
        if (type.job().touchesWorld()) {
            MinionActionEvent event =
                    new MinionActionEvent(minion.id(), minion.owner(), minion.type(), level.level(), where);
            server.getPluginManager().callEvent(event);
            return event.isCancelled();
        }
        AsyncMinionActionEvent event =
                new AsyncMinionActionEvent(minion.id(), minion.owner(), minion.type(), level.level(), where);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    private void announce(Minion minion, MinionType type, MinionLevel level, Location where, List<StockItem> produced) {
        List<ItemStack> items = new ArrayList<>(produced.size());
        for (StockItem item : produced) {
            Material material = Material.matchMaterial(item.material());
            if (material != null) {
                items.add(new ItemStack(material, item.amount()));
            }
        }
        if (type.job().touchesWorld()) {
            server.getPluginManager()
                    .callEvent(new MinionActedEvent(
                            minion.id(), minion.owner(), minion.type(), level.level(), where, items));
            return;
        }
        server.getPluginManager()
                .callEvent(new AsyncMinionActedEvent(
                        minion.id(), minion.owner(), minion.type(), level.level(), where, items));
    }

    static List<StockItem> dropsOf(Block block, @Nullable ItemStack tool) {
        List<StockItem> items = new ArrayList<>();
        for (ItemStack stack : tool == null ? block.getDrops() : block.getDrops(tool)) {
            items.add(new StockItem(stack.getType().name(), stack.getAmount()));
        }
        return items;
    }

    static @Nullable Block blockAt(World world, BlockPosition position) {
        if (!world.isChunkLoaded(position.chunkX(), position.chunkZ())) {
            return null;
        }
        if (!Bukkit.isOwnedByCurrentRegion(world, position.chunkX(), position.chunkZ())) {
            return null;
        }
        return world.getBlockAt(position.x(), position.y(), position.z());
    }

    static @Nullable ItemStack toolOf(MinionLevel level) {
        Material material = Material.matchMaterial(level.heldItem());
        return material == null ? null : new ItemStack(material);
    }
}
