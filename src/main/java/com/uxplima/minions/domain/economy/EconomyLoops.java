package com.uxplima.minions.domain.economy;

import java.util.Objects;

import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionJob;

public final class EconomyLoops {

    private EconomyLoops() {}

    public static boolean mayBurn(FuelOrigin origin, LoopSwitches switches) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(switches, "switches");
        return origin != FuelOrigin.MINION_OUTPUT || switches.fuelFromMinionOutput();
    }

    public static boolean mayFeed(MinionId feeder, MinionId target, MinionJob targetJob, LoopSwitches switches) {
        Objects.requireNonNull(feeder, "feeder");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetJob, "targetJob");
        Objects.requireNonNull(switches, "switches");
        if (feeder.equals(target)) {
            return false;
        }
        return targetJob != MinionJob.FEEDER || switches.feederFeedsFeeder();
    }

    public static boolean paysFor(MobOrigin origin, LoopSwitches switches) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(switches, "switches");
        return origin != MobOrigin.SPAWNER_MINION || switches.slayerPaidForSpawnerMob();
    }
}
