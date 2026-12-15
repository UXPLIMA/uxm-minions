package com.uxplima.minions.domain;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record MinionLevel(
        int level,
        int actionIntervalTicks,
        int range,
        int storageSlots,
        boolean smelts,
        double sellMultiplier,
        double tax,
        String heldItem,
        ArmourColour armour,
        int fuelPerAction,
        Multiply multiply) {

    public MinionLevel {
        if (level < 1) {
            throw new IllegalArgumentException("a level starts at 1, got: " + level);
        }
        if (actionIntervalTicks < 1) {
            throw new IllegalArgumentException("action-interval must be at least 1 tick, got: " + actionIntervalTicks);
        }
        if (range < 1) {
            throw new IllegalArgumentException("range must be at least 1, got: " + range);
        }
        if (storageSlots < 1) {
            throw new IllegalArgumentException("storage must hold at least one slot, got: " + storageSlots);
        }
        if (sellMultiplier <= 0) {
            throw new IllegalArgumentException("sell-multiplier must be above zero, got: " + sellMultiplier);
        }
        if (tax < 0 || tax >= 1) {
            throw new IllegalArgumentException("tax is a fraction below one, got: " + tax);
        }
        Objects.requireNonNull(heldItem, "heldItem");
        Objects.requireNonNull(armour, "armour");
        if (fuelPerAction < 0) {
            throw new IllegalArgumentException("fuel-per-action must not be negative, got: " + fuelPerAction);
        }
        Objects.requireNonNull(multiply, "multiply");
    }

    public MinionLevel(
            int level,
            int actionIntervalTicks,
            int range,
            int storageSlots,
            boolean smelts,
            double sellMultiplier,
            double tax,
            String heldItem,
            ArmourColour armour,
            int fuelPerAction) {
        this(
                level,
                actionIntervalTicks,
                range,
                storageSlots,
                smelts,
                sellMultiplier,
                tax,
                heldItem,
                armour,
                fuelPerAction,
                Multiply.none());
    }

    public double payoutFor(double gross) {
        if (gross < 0) {
            throw new IllegalArgumentException("a gross amount is never negative, got: " + gross);
        }
        return gross * sellMultiplier * (1.0 - tax);
    }

    public boolean improvesOn(@Nullable MinionLevel previous) {
        if (previous == null) {
            return true;
        }
        return actionIntervalTicks < previous.actionIntervalTicks
                || range > previous.range
                || storageSlots > previous.storageSlots
                || sellMultiplier > previous.sellMultiplier
                || tax < previous.tax
                || (smelts && !previous.smelts)
                || multiply.chance() > previous.multiply.chance()
                || multiply.extra() > previous.multiply.extra();
    }
}
