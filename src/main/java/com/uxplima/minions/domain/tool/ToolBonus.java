package com.uxplima.minions.domain.tool;

import java.util.Map;
import java.util.Objects;

public record ToolBonus(boolean enabled, Yield yield, Speed speed, Wear wear) {

    private static final ToolBonus OFF = new ToolBonus(false, Yield.none(), Speed.none(), Wear.none());

    public ToolBonus {
        Objects.requireNonNull(yield, "yield");
        Objects.requireNonNull(speed, "speed");
        Objects.requireNonNull(wear, "wear");
    }

    public static ToolBonus off() {
        return OFF;
    }

    public int multiply(int amount, Map<String, Integer> enchantments, double roll) {
        Objects.requireNonNull(enchantments, "enchantments");
        if (!enabled || amount < 1) {
            return Math.max(0, amount);
        }
        int level = levelOf(enchantments, yield.enchantment());
        if (level < 1 || roll >= yield.chance()) {
            return amount;
        }
        return amount + (int) Math.floor(level * yield.extraPerLevel());
    }

    public double intervalFactor(Map<String, Integer> enchantments) {
        Objects.requireNonNull(enchantments, "enchantments");
        if (!enabled) {
            return 1.0d;
        }
        int level = levelOf(enchantments, speed.enchantment());
        if (level < 1) {
            return 1.0d;
        }
        return Math.max(speed.floor(), 1.0d - level * speed.perLevel());
    }

    public boolean wears(Map<String, Integer> enchantments, double roll) {
        Objects.requireNonNull(enchantments, "enchantments");
        if (!enabled) {
            return true;
        }
        int level = levelOf(enchantments, wear.enchantment());
        if (level < 1) {
            return true;
        }
        return roll >= Math.min(1.0d, level * wear.skipChancePerLevel());
    }

    private static int levelOf(Map<String, Integer> enchantments, String wanted) {
        if (wanted.isBlank()) {
            return 0;
        }
        for (Map.Entry<String, Integer> held : enchantments.entrySet()) {
            if (held.getKey().equalsIgnoreCase(wanted)) {
                return Math.max(0, held.getValue());
            }
        }
        return 0;
    }

    public record Yield(String enchantment, double extraPerLevel, double chance) {

        public Yield {
            Objects.requireNonNull(enchantment, "enchantment");
            if (!Double.isFinite(extraPerLevel) || extraPerLevel < 0) {
                throw new IllegalArgumentException("extra-per-level is a finite number at or above zero");
            }
            if (!Double.isFinite(chance) || chance < 0 || chance > 1) {
                throw new IllegalArgumentException("a chance is between zero and one, got: " + chance);
            }
        }

        public static Yield none() {
            return new Yield("", 0, 0);
        }
    }

    public record Speed(String enchantment, double perLevel, double floor) {

        public Speed {
            Objects.requireNonNull(enchantment, "enchantment");
            if (!Double.isFinite(perLevel) || perLevel < 0) {
                throw new IllegalArgumentException("the interval factor per level is finite and not negative");
            }
            if (!Double.isFinite(floor) || floor <= 0 || floor > 1) {
                throw new IllegalArgumentException("the interval floor is above zero and at most one");
            }
        }

        public static Speed none() {
            return new Speed("", 0, 1);
        }
    }

    public record Wear(String enchantment, double skipChancePerLevel) {

        public Wear {
            Objects.requireNonNull(enchantment, "enchantment");
            if (!Double.isFinite(skipChancePerLevel) || skipChancePerLevel < 0) {
                throw new IllegalArgumentException("the skip chance per level is finite and not negative");
            }
        }

        public static Wear none() {
            return new Wear("", 0);
        }
    }
}
