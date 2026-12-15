package com.uxplima.minions.adapter.inbound.gui;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;

import com.uxplima.minions.adapter.outbound.Words;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.condition.ConditionRequest;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.MoneyCondition;
import com.uxplima.uxmlib.condition.OperandResolver;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.CommandSink;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Styler;

public final class MenuPurse {

    private final Wallet wallet;
    private final Words words;

    private final Log log;

    private final Map<String, MoneyCondition> reads = new ConcurrentHashMap<>();

    private final Map<String, ActionList> takes = new ConcurrentHashMap<>();

    private final Scheduler scheduler;
    private final Styler styler;

    public MenuPurse(Scheduler scheduler, Wallet wallet, Log log, Words words, Styler styler) {
        this.words = Objects.requireNonNull(words, "words");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.log = Objects.requireNonNull(log, "log");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    public boolean canAfford(Player player, String expression) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(expression, "expression");
        if (expression.isBlank()) {
            return false;
        }
        try {
            return reads.computeIfAbsent(expression, MoneyCondition::parse).test(request(player));
        } catch (IllegalArgumentException unreadable) {
            log.warn("A money condition could not be read, so it refuses: {}", expression, unreadable);
            return false;
        }
    }

    public boolean charge(Player player, String amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        if (amount.isBlank()) {
            return true;
        }
        try {
            takes.computeIfAbsent(amount, MenuPurse::costOf).run(context(player));
            return true;
        } catch (ActionCostException unaffordable) {
            return false;
        } catch (IllegalArgumentException unreadable) {
            log.warn("A price could not be read, so nothing was charged and nothing was given: {}", amount, unreadable);
            return false;
        }
    }

    private static ActionList costOf(String amount) {
        return ActionList.parse(List.of("[take-money] " + amount.strip()));
    }

    private ConditionRequest request(Player player) {
        return ConditionRequest.builder(resolver())
                .player(player)
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .build();
    }

    private ActionContext context(Player player) {
        return ActionContext.builder(resolver())
                .style(line -> styler.tokens(line, words.localeOf(player)))
                .words(path -> words.coloured(player, "@" + path))
                .perReader(
                        (each, path) -> words.coloured(each instanceof Player one ? one : player, "@" + path),
                        (each, line) -> styler.tokens(line, words.localeOf(each instanceof Player one ? one : player)))
                .player(player)
                .target(player)
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .broadcast(Audience.empty())
                .consoleSink(CommandSink.noop())
                .barShown((reader, bar) -> {})
                .playerSink(CommandSink.noop())
                .later(takesTheBarDown(player))
                .build();
    }

    private static OperandResolver resolver() {
        return Operands.standard();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
