package com.uxplima.minions.application.work;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import com.uxplima.minions.application.port.Durability;
import com.uxplima.minions.application.port.GivenTools;
import com.uxplima.minions.application.port.ToolWear;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.minions.domain.tool.ToolBonus;
import com.uxplima.minions.domain.tool.ToolRule;

public final class ToolPolicy {

    public record Rules(boolean durability, boolean breaksWhenWornOut) {}

    private final ToolWear wear;

    private final GivenTools given;

    private final Durability durability;

    private final Supplier<Rules> rules;

    private final Supplier<ToolBonus> bonus;

    private final DoubleSupplier roll;

    private static final int REMEMBERED = 4096;

    private final Map<MinionId, GivenTools.Given> held = new ConcurrentHashMap<>();

    public ToolPolicy(
            ToolWear wear,
            GivenTools given,
            Durability durability,
            Supplier<Rules> rules,
            Supplier<ToolBonus> bonus,
            DoubleSupplier roll) {
        this.wear = Objects.requireNonNull(wear, "wear");
        this.given = Objects.requireNonNull(given, "given");
        this.durability = Objects.requireNonNull(durability, "durability");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.bonus = Objects.requireNonNull(bonus, "bonus");
        this.roll = Objects.requireNonNull(roll, "roll");
    }

    public ToolPolicy(ToolWear wear, Durability durability, Supplier<Rules> rules) {
        this(wear, new NoneGiven(), durability, rules, ToolBonus::off, () -> 0.0d);
    }

    public boolean usable(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        Rules written = rules.get();
        if (!written.durability()) {
            return true;
        }
        return ToolRule.usable(wear.usedBy(minion.id()), maxDurabilityOf(minion, level), written.breaksWhenWornOut());
    }

    public void spend(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        if (!rules.get().durability() || maxDurabilityOf(minion, level) <= 0) {
            return;
        }
        if (!bonus.get().wears(enchantmentsOf(minion), roll.getAsDouble())) {
            return;
        }
        wear.wear(minion.id());
    }

    public int usedBy(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        return rules.get().durability() ? wear.usedBy(minion.id()) : 0;
    }

    public int maxDurabilityOf(MinionLevel level) {
        Objects.requireNonNull(level, "level");
        return durability.of(level.heldItem());
    }

    public int maxDurabilityOf(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        return durability.of(heldItemOf(minion, level));
    }

    public String heldItemOf(Minion minion, MinionLevel level) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(level, "level");
        GivenTools.Given tool = givenTo(minion);
        return tool.isPresent() ? tool.material() : level.heldItem();
    }

    public List<StockItem> multiply(Minion minion, List<StockItem> produced) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(produced, "produced");
        ToolBonus written = bonus.get();
        Map<String, Integer> enchantments = enchantmentsOf(minion);
        if (produced.isEmpty() || enchantments.isEmpty()) {
            return produced;
        }
        double rolled = roll.getAsDouble();
        List<StockItem> after = new ArrayList<>(produced.size());
        for (StockItem item : produced) {
            int amount = written.multiply(item.amount(), enchantments, rolled);
            after.add(amount == item.amount() ? item : new StockItem(item.material(), amount));
        }
        return List.copyOf(after);
    }

    public int shorten(Minion minion, int intervalTicks) {
        Objects.requireNonNull(minion, "minion");
        Map<String, Integer> enchantments = enchantmentsOf(minion);
        if (enchantments.isEmpty()) {
            return intervalTicks;
        }
        double factor = bonus.get().intervalFactor(enchantments);
        return (int) Math.max(1L, Math.round(intervalTicks * factor));
    }

    public boolean breaks() {
        return rules.get().breaksWhenWornOut();
    }

    public boolean enabled() {
        return rules.get().durability();
    }

    public void replace(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        wear.reset(minion.id());
        given.take(minion.id());
        held.remove(minion.id());
    }

    public void give(Minion minion, GivenTools.Given tool) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(tool, "tool");
        wear.reset(minion.id());
        if (tool.isPresent()) {
            given.give(minion.id(), tool);
            held.put(minion.id(), tool);
            return;
        }
        given.take(minion.id());
        held.remove(minion.id());
    }

    public GivenTools.Given givenTo(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        if (held.size() > REMEMBERED) {
            held.clear();
        }
        return held.computeIfAbsent(minion.id(), id -> given.of(id).orElseGet(GivenTools.Given::none));
    }

    public int remembered() {
        return held.size();
    }

    public void forget(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        held.remove(minion);
    }

    private Map<String, Integer> enchantmentsOf(Minion minion) {
        return givenTo(minion).enchantments();
    }

    private static final class NoneGiven implements GivenTools {

        @Override
        public java.util.Optional<Given> of(MinionId minion) {
            return java.util.Optional.of(Given.none());
        }

        @Override
        public void give(MinionId minion, Given tool) {}

        @Override
        public void take(MinionId minion) {}
    }
}
