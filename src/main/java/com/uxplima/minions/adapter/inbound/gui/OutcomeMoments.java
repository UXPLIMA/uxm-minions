package com.uxplima.minions.adapter.inbound.gui;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.minions.adapter.outbound.PluginSettings;
import com.uxplima.minions.adapter.outbound.Words;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Styler;

public final class OutcomeMoments {

    public static final String REFUSED = "refused";

    public static final String UPGRADED = "upgraded";

    public static final String SOLD = "sold";

    private final Server server;
    private final Words words;
    private final Scheduler scheduler;
    private final Supplier<PluginSettings.Snapshot> settings;
    private final Wallet wallet;
    private final Styler styler;

    public OutcomeMoments(
            Server server,
            Scheduler scheduler,
            Supplier<PluginSettings.Snapshot> settings,
            Wallet wallet,
            Words words,
            Styler styler) {
        this.words = Objects.requireNonNull(words, "words");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    public void forKey(Player player, Keys key) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(key, "key");
        switch (key) {
            case UPGRADED, CONSUMED -> fire(player, UPGRADED);
            case BANK_COLLECTED -> fire(player, SOLD);
            default -> {
                if (key.isRefusal()) {
                    fire(player, REFUSED);
                }
            }
        }
    }

    public void fire(Player player, String name) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(name, "name");
        List<String> lines = settings.get().effects(name);
        if (lines.isEmpty()) {
            return;
        }
        scheduler.entity(player, () -> run(player, lines));
    }

    private void run(Player player, List<String> lines) {
        ActionContext context = contextFor(player);
        for (String line : lines) {
            try {
                ActionList.parse(List.of(line)).run(context);
            } catch (IllegalArgumentException unreadable) {
                server.getLogger()
                        .warning("This line of an effects list cannot be read, so it did nothing: " + line + " ("
                                + unreadable.getMessage() + ")");
            } catch (ActionCostException unaffordable) {
                server.getLogger()
                        .fine("This line of an effects list asked for a cost the player could not pay: " + line + " ("
                                + unaffordable.getMessage() + ")");
            }
        }
    }

    private ActionContext contextFor(Player player) {
        return ActionContext.builder(Operands.standard())
                .style(line -> styler.tokens(line, words.localeOf(player)))
                .words(path -> words.coloured(player, "@" + path))
                .perReader(
                        (each, path) -> words.coloured(each instanceof Player one ? one : player, "@" + path),
                        (each, line) -> styler.tokens(line, words.localeOf(each instanceof Player one ? one : player)))
                .player(player)
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .broadcast(server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((reader, bar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .later(takesTheBarDown(player))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
