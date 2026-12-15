package com.uxplima.minions.domain.fuel;

import java.util.Objects;

public record FuelCharge(String tierId, int speedPercent, int remainingActions) {

    public FuelCharge {
        Objects.requireNonNull(tierId, "tierId");
        if (speedPercent < 0 || speedPercent > FuelTier.MAX_SPEED_PERCENT) {
            throw new IllegalArgumentException(
                    "speed-percent is between 0 and " + FuelTier.MAX_SPEED_PERCENT + ", got: " + speedPercent);
        }
        if (remainingActions < 0) {
            throw new IllegalArgumentException("remaining actions must not be negative, got: " + remainingActions);
        }
    }

    public static FuelCharge full(FuelTier tier) {
        Objects.requireNonNull(tier, "tier");
        return new FuelCharge(tier.id(), tier.speedPercent(), tier.actions());
    }

    public static FuelCharge empty() {
        return new FuelCharge("", 0, 0);
    }

    public boolean canPay(int cost) {
        if (cost < 0) {
            throw new IllegalArgumentException("a fuel cost is never negative, got: " + cost);
        }
        return remainingActions >= cost;
    }

    public FuelCharge spend(int cost) {
        if (!canPay(cost)) {
            throw new IllegalStateException("a minion cannot spend " + cost + " of " + remainingActions);
        }
        return new FuelCharge(tierId, speedPercent, remainingActions - cost);
    }

    public boolean isEmpty() {
        return remainingActions == 0;
    }
}
