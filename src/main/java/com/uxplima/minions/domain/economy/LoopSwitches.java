package com.uxplima.minions.domain.economy;

public record LoopSwitches(boolean fuelFromMinionOutput, boolean feederFeedsFeeder, boolean slayerPaidForSpawnerMob) {

    public static LoopSwitches closed() {
        return new LoopSwitches(false, false, false);
    }
}
