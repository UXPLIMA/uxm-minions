package com.uxplima.minions.adapter.outbound.job;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Tameable;
import org.bukkit.inventory.ItemStack;

import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.application.port.WorkArea;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.economy.EconomyLoops;
import com.uxplima.minions.domain.economy.LoopSwitches;
import com.uxplima.minions.domain.economy.MobOrigin;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.uxmlib.content.ContentNames;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class MobJob {

    public record Targets(boolean tamed, boolean named, boolean passive) {

        public static Targets hostileOnly() {
            return new Targets(false, false, false);
        }
    }

    private final Scheduler scheduler;

    private final SpawnerOrigins origins;

    private final Supplier<LoopSwitches> loops;

    private final Supplier<Targets> targets;

    private final MinionKills kills;

    public MobJob(
            Scheduler scheduler,
            SpawnerOrigins origins,
            MinionKills kills,
            Supplier<LoopSwitches> loops,
            Supplier<Targets> targets) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.origins = Objects.requireNonNull(origins, "origins");
        this.kills = Objects.requireNonNull(kills, "kills");
        this.loops = Objects.requireNonNull(loops, "loops");
        this.targets = Objects.requireNonNull(targets, "targets");
    }

    JobRunner.Yield slay(World world, Minion minion, MinionType type, MinionLevel level, WorkArea area) {
        Location centre = centreOf(world, minion);
        if (!maySearch(world, centre, level.range())) {
            return JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO);
        }
        Targets allowed = targets.get();
        for (Entity entity : world.getNearbyEntities(centre, level.range(), level.range(), level.range())) {
            if (!(entity instanceof LivingEntity mob) || mob.isDead()) {
                continue;
            }
            if (!mayTouch(mob, type, allowed) || !inside(area, mob)) {
                continue;
            }
            MobOrigin origin = origins.originOf(mob);
            kills.mark(mob, minion.id(), paidFor(origin));
            scheduler.entity(mob, () -> mob.setHealth(0.0));
            return JobRunner.Yield.of(List.of());
        }
        return JobRunner.Yield.blocked("no-mob");
    }

    JobRunner.Yield sweep(World world, Minion minion, MinionType type, MinionLevel level, WorkArea area) {
        Location centre = centreOf(world, minion);
        if (!maySearch(world, centre, level.range())) {
            return JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO);
        }
        List<StockItem> taken = new ArrayList<>();
        for (Entity entity : world.getNearbyEntities(centre, level.range(), level.range(), level.range())) {
            if (!(entity instanceof Item dropped) || dropped.isDead() || !inside(area, dropped)) {
                continue;
            }
            ItemStack stack = dropped.getItemStack();
            if (!type.targets(ContentNames.of(stack).toUpperCase(java.util.Locale.ROOT))) {
                continue;
            }
            taken.add(new StockItem(stack.getType().name(), stack.getAmount()));
            scheduler.entity(dropped, dropped::remove);
        }
        return taken.isEmpty() ? JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO) : JobRunner.Yield.of(taken);
    }

    private static boolean mayTouch(LivingEntity mob, MinionType type, Targets allowed) {
        if (mob instanceof Tameable tameable && tameable.isTamed() && !allowed.tamed()) {
            return false;
        }
        if (mob.customName() != null && !allowed.named()) {
            return false;
        }
        boolean hostile = mob instanceof Monster;
        if (!hostile && !allowed.passive()) {
            return false;
        }
        return type.targets(ContentNames.of(mob).toUpperCase(java.util.Locale.ROOT));
    }

    private static boolean inside(WorkArea area, Entity entity) {
        Location at = entity.getLocation();
        return at != null && area.covers(at.getBlockX(), at.getBlockZ());
    }

    private boolean paidFor(MobOrigin origin) {
        return EconomyLoops.paysFor(origin, loops.get());
    }

    static boolean maySearch(World world, Location centre, int range) {
        int chunks = (range >> 4) + 1;
        return org.bukkit.Bukkit.isOwnedByCurrentRegion(
                world, centre.getBlockX() >> 4, centre.getBlockZ() >> 4, chunks);
    }

    private static Location centreOf(World world, Minion minion) {
        return new Location(
                world,
                minion.position().x() + 0.5,
                minion.position().y(),
                minion.position().z() + 0.5);
    }
}
