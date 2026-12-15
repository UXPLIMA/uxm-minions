package com.uxplima.minions.adapter.outbound.job;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;

import com.uxplima.minions.adapter.inbound.listener.PlayerPositions;
import com.uxplima.minions.adapter.outbound.Words;
import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.application.port.TrustList;
import com.uxplima.minions.application.port.WorkArea;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.OperandResolver;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.CommandSink;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.style.Styler;

public final class HealJob {

    private final Scheduler scheduler;
    private final Words words;

    private final TrustList trust;

    private final Wallet wallet;

    private final ItemStore items;

    private final PlayerPositions positions;
    private final Styler styler;

    private final Map<String, Parsed> parsed = new HashMap<>();

    public HealJob(
            Scheduler scheduler,
            TrustList trust,
            Wallet wallet,
            ItemStore items,
            PlayerPositions positions,
            Words words,
            Styler styler) {
        this.words = Objects.requireNonNull(words, "words");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.items = Objects.requireNonNull(items, "items");
        this.positions = Objects.requireNonNull(positions, "positions");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    JobRunner.Yield heal(World world, Minion minion, MinionType type, MinionLevel level, WorkArea area) {
        ActionList actions = listFor(type);
        Location centre = new Location(
                world,
                minion.position().x() + 0.5,
                minion.position().y(),
                minion.position().z() + 0.5);
        List<UUID> candidates = new ArrayList<>(trust.trustedOn(minion.id()));
        if (!candidates.contains(minion.owner())) {
            candidates.add(minion.owner());
        }
        int reached = 0;
        for (UUID candidate : candidates) {
            PlayerPositions.Standing standing = positions.of(candidate).orElse(null);
            if (standing == null
                    || !inRange(centre, standing, level.range())
                    || !area.covers(standing.x(), standing.z())) {
                continue;
            }
            reached++;
            run(actions, minion, standing.player());
        }
        return reached == 0 ? JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO) : JobRunner.Yield.of(List.of());
    }

    private void run(ActionList actions, Minion minion, Player target) {
        scheduler.entity(target, () -> {
            try {
                actions.run(contextFor(minion, target));
            } catch (ActionCostException refused) {
                // ignored
            }
        });
    }

    private static boolean inRange(Location centre, PlayerPositions.Standing standing, int range) {
        World world = centre.getWorld();
        if (world == null || !world.getName().equals(standing.world())) {
            return false;
        }
        double dx = standing.x() + 0.5 - centre.getX();
        double dy = standing.y() - centre.getY();
        double dz = standing.z() + 0.5 - centre.getZ();
        return dx * dx + dy * dy + dz * dz <= (double) range * range;
    }

    private ActionList listFor(MinionType type) {
        Parsed held = parsed.get(type.id().value());
        if (held != null && held.written().equals(type.effects())) {
            return held.actions();
        }
        ActionList built = ActionList.parse(type.effects());
        parsed.put(type.id().value(), new Parsed(List.copyOf(type.effects()), built));
        return built;
    }

    private ActionContext contextFor(Minion minion, Player target) {
        return ActionContext.builder(resolverFor(minion))
                .style(line -> styler.tokens(line, words.localeOf(target)))
                .words(path -> words.coloured(target, "@" + path))
                .perReader(
                        (each, path) -> words.coloured(each instanceof Player one ? one : target, "@" + path),
                        (each, line) -> styler.tokens(line, words.localeOf(each instanceof Player one ? one : target)))
                .player(target)
                .wallet(wallet)
                .itemStore(items)
                .broadcast(Audience.empty())
                .consoleSink(CommandSink.noop())
                .barShown((reader, bar) -> {})
                .playerSink(CommandSink.noop())
                .later(takesTheBarDown(target))
                .build();
    }

    private static OperandResolver resolverFor(Minion minion) {
        return (player, template) -> {
            String filled = template.replace("%minion_level%", String.valueOf(minion.level()))
                    .replace("%minion_actions%", String.valueOf(minion.actionsPerformed()));
            return Operands.standard().resolve(player, filled);
        };
    }

    private record Parsed(List<String> written, ActionList actions) {}

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
