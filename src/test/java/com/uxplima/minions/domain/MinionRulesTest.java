package com.uxplima.minions.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Map;
import java.util.Set;

import com.uxplima.minions.domain.fuel.FuelCharge;
import com.uxplima.minions.domain.fuel.FuelTier;
import com.uxplima.minions.domain.fuel.FuelTiers;
import com.uxplima.minions.domain.limit.LimitDecision;
import com.uxplima.minions.domain.limit.LimitSettings;
import com.uxplima.minions.domain.limit.PlacementLimits;
import com.uxplima.minions.domain.stock.Stock;
import com.uxplima.minions.domain.stock.StockChange;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.minions.domain.work.ActionTimer;
import org.junit.jupiter.api.Test;

class MinionRulesTest {

    private static final ArmourColour WHITE = new ArmourColour(255, 255, 255);
    private static final MinionTypeId MINER = new MinionTypeId("miner");

    private static MinionLevel level(int level, int interval, int slots) {
        return new MinionLevel(level, interval, 2, slots, false, 1.0, 0.0, "WOODEN_PICKAXE", WHITE, 1);
    }

    @Test
    void stockCountsSlotsPerMaterialAndRefusesAnOverflow() {
        Stock stock = Stock.empty(2);
        StockChange first = stock.add("cobblestone", 64);
        Stock held = ((StockChange.Stored) first).stock();

        assertThat(held.usedSlots()).isEqualTo(1);
        assertThat(held.amountOf("COBBLESTONE")).isEqualTo(64);
        Stock two = ((StockChange.Stored) held.add("coal", 1)).stock();
        assertThat(two.usedSlots()).isEqualTo(2);
        assertThat(two.add("iron_ore", 1)).isInstanceOf(StockChange.Full.class);
        assertThat(two.add("coal", 63)).isInstanceOf(StockChange.Stored.class);
    }

    @Test
    void removingTakesAMaterialAwayWhenItRunsOut() {
        Stock stock = ((StockChange.Stored) Stock.empty(3).add("coal", 10)).stock();

        assertThat(stock.remove("coal", 4).amountOf("coal")).isEqualTo(6);
        assertThat(stock.remove("coal", 99).totalItems()).isZero();
        assertThat(stock.remove("diamond", 1)).isEqualTo(stock);
        assertThat(stock.freeItems()).isEqualTo(3 * 64 - 10);
    }

    @Test
    void aCurveHasNoGapsAndEveryLevelBuysSomething() {
        LevelCurve curve = new LevelCurve(List.of(level(1, 40, 1), level(2, 30, 1), level(3, 30, 2)));

        assertThat(curve.top()).isEqualTo(3);
        assertThat(curve.next(1)).contains(level(2, 30, 1));
        assertThat(curve.next(3)).isEmpty();
        assertThatThrownBy(() -> new LevelCurve(List.of(level(1, 40, 1), level(3, 30, 1))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gap");
        assertThatThrownBy(() -> new LevelCurve(List.of(level(1, 40, 1), level(2, 40, 1))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("buys nothing");
    }

    @Test
    void aPayoutAppliesTheMultiplierAndTheTax() {
        MinionLevel taxed = new MinionLevel(1, 20, 2, 1, false, 1.5, 0.2, "STONE", WHITE, 0);

        assertThat(taxed.payoutFor(100)).isCloseTo(120.0, within(1e-9));
    }

    @Test
    void fuelCutsTheIntervalAndRunsOut() {
        FuelTier coal = new FuelTier("coal", "coal", 25, 2);
        FuelTiers tiers = new FuelTiers(List.of(coal));
        FuelCharge charge = FuelCharge.full(tiers.forItem("COAL").orElseThrow());

        assertThat(ActionTimer.effectiveTicks(40, charge.speedPercent())).isEqualTo(30);
        assertThat(charge.spend(1).spend(1).isEmpty()).isTrue();
        assertThatThrownBy(() -> charge.spend(3)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new FuelTier("lava", "lava_bucket", 95, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FuelTiers(List.of(coal, coal))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anActionNeverTakesLessThanATick() {
        assertThat(ActionTimer.effectiveTicks(1, 90)).isEqualTo(1);
        assertThat(ActionTimer.isDue(100, 140, 40)).isTrue();
        assertThat(ActionTimer.isDue(100, 139, 40)).isFalse();
    }

    @Test
    void aMultiplyAddsExtraCopiesOnlyWhenTheRollLands() {
        Multiply doubled = new Multiply(0.25, 1);
        List<StockItem> produced = List.of(new StockItem("coal", 2));

        assertThat(doubled.applyTo(produced, 0.1)).containsExactly(new StockItem("COAL", 4));
        assertThat(doubled.applyTo(produced, 0.5)).isEqualTo(produced);
        assertThat(Multiply.none().applies()).isFalse();
    }

    @Test
    void placementLimitsAreCheckedInOrder() {
        LimitSettings settings = new LimitSettings(5, Map.of(MINER, 2), 3, false, Set.of("Spawn"));

        assertThat(PlacementLimits.check(request(settings, "spawn", 0, 0, 0, 0, false)))
                .isEqualTo(new LimitDecision.WorldNotAllowed("spawn"));
        assertThat(PlacementLimits.check(request(settings, "world", 5, 0, 0, 0, false)))
                .isEqualTo(new LimitDecision.OverTotal(5, 5));
        assertThat(PlacementLimits.check(request(settings, "world", 5, 0, 0, 2, false))
                        .allowed())
                .isTrue();
        assertThat(PlacementLimits.check(request(settings, "world", 2, 2, 0, 0, false)))
                .isEqualTo(new LimitDecision.OverType(MINER, 2, 2));
        assertThat(PlacementLimits.check(request(settings, "world", 1, 1, 3, 0, false)))
                .isEqualTo(new LimitDecision.OverChunkDensity(3, 3));
        assertThat(PlacementLimits.check(request(settings, "spawn", 99, 99, 99, 0, true))
                        .allowed())
                .isTrue();
    }

    private static PlacementLimits.LimitRequest request(
            LimitSettings settings, String world, int scope, int ofType, int inChunk, int granted, boolean bypass) {
        return new PlacementLimits.LimitRequest(settings, MINER, world, scope, ofType, inChunk, granted, bypass);
    }
}
