package com.uxplima.minions.application.work;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.fuel.FuelCharge;
import com.uxplima.minions.domain.fuel.FuelTier;
import com.uxplima.minions.domain.fuel.FuelTiers;
import com.uxplima.minions.domain.work.ActionTimer;

public final class FuelPolicy {

    private final boolean enabled;

    private final FuelTiers tiers;

    public FuelPolicy(boolean enabled, FuelTiers tiers) {
        this.enabled = enabled;
        this.tiers = Objects.requireNonNull(tiers, "tiers");
    }

    public static FuelPolicy off() {
        return new FuelPolicy(false, FuelTiers.none());
    }

    public boolean enabled() {
        return enabled;
    }

    public FuelTiers tiers() {
        return tiers;
    }

    public boolean canAct(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        if (!enabled) {
            return true;
        }
        return minion.fuel().canPay(level.fuelPerAction());
    }

    public int intervalTicks(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        int speed = enabled ? minion.fuel().speedPercent() : 0;
        return ActionTimer.effectiveTicks(level.actionIntervalTicks(), speed);
    }

    public FuelCharge spend(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        if (!enabled) {
            return minion.fuel();
        }
        return minion.fuel().spend(level.fuelPerAction());
    }

    public Optional<FuelTier> tierFor(String material) {
        return tiers.forItem(material);
    }

    public FuelCharge charge(FuelTier tier) {
        return FuelCharge.full(tier);
    }
}
