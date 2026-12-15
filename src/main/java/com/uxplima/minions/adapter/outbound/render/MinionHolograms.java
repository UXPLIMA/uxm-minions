package com.uxplima.minions.adapter.outbound.render;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.minions.adapter.outbound.PluginSettings;
import com.uxplima.minions.application.message.Tokens;
import com.uxplima.minions.application.work.MinionStatus;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologram;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class MinionHolograms {

    private static final String NEARLY_FULL = "@minion.talk.nearly-full";

    private static final Duration TALK_LENGTH = Duration.ofSeconds(4);

    private static final Duration ONE_TICK = Duration.ofMillis(50);

    private final Server server;

    private final Scheduler scheduler;

    private final HologramPackets packets;

    private final Messages messages;

    private final MinionStatus status;

    private final Supplier<PluginSettings.Snapshot> settings;

    private final Supplier<com.uxplima.minions.application.catalogue.MinionTypes> types;

    private final Map<MinionId, Lines> lines = new ConcurrentHashMap<>();

    private final Map<MinionId, PacketHologram> drawn = new ConcurrentHashMap<>();

    private final Map<MinionId, Talk> talking = new ConcurrentHashMap<>();

    public MinionHolograms(
            Server server,
            Scheduler scheduler,
            HologramPackets packets,
            Messages messages,
            MinionStatus status,
            Supplier<PluginSettings.Snapshot> settings,
            Supplier<com.uxplima.minions.application.catalogue.MinionTypes> types) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.status = Objects.requireNonNull(status, "status");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.types = Objects.requireNonNull(types, "types");
    }

    public void update(Minion minion, int usedSlots, int capacitySlots) {
        Objects.requireNonNull(minion, "minion");
        PluginSettings.Hologram rules = settings.get().hologram();
        if (!rules.enabled() || rules.lines().isEmpty()) {
            forget(minion.id());
            return;
        }
        World world = server.getWorld(minion.position().world());
        if (world == null) {
            forget(minion.id());
            return;
        }
        lines.put(
                minion.id(),
                new Lines(
                        minion.name()
                                .map(com.uxplima.minions.domain.MinionName::value)
                                .orElse(""),
                        minion.type(),
                        minion.level(),
                        usedSlots,
                        capacitySlots));
        drawn.computeIfAbsent(minion.id(), id -> draw(world, minion, rules));
    }

    public void speak(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        PluginSettings.Render rules = settings.get().render();
        List<String> said = rules.talkLines();
        if (!rules.talk() || said.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        long gap = (long) rules.talkIntervalTicks() * ONE_TICK.toMillis();
        Talk last = talking.get(minion);
        if (last != null && now - last.saidAt() < gap) {
            return;
        }
        Lines values = lines.get(minion);
        boolean nearlyFull = values != null && values.capacity() > 0 && values.used() * 10 >= values.capacity() * 9;
        String line =
                nearlyFull ? NEARLY_FULL : said.get(ThreadLocalRandom.current().nextInt(said.size()));
        talking.put(minion, new Talk(line, now));
    }

    public void forget(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        lines.remove(minion);
        talking.remove(minion);
        PacketHologram hologram = drawn.remove(minion);
        if (hologram != null) {
            scheduler.region(hologram.anchor(), hologram::remove);
        }
    }

    public void forgetAll() {
        for (MinionId minion : drawn()) {
            forget(minion);
        }
    }

    public Set<MinionId> drawn() {
        return Set.copyOf(drawn.keySet());
    }

    private PacketHologram draw(World world, Minion minion, PluginSettings.Hologram rules) {
        Location anchor = new Location(
                world,
                minion.position().x() + 0.5,
                minion.position().y() + rules.offsetY(),
                minion.position().z() + 0.5);
        MinionId id = minion.id();
        return PacketHologram.show(
                packets,
                scheduler,
                anchor,
                rules.appearance(),
                viewer -> linesFor(id, viewer),
                rules.viewDistance(),
                ONE_TICK.multipliedBy(rules.updateIntervalTicks()));
    }

    private List<Component> linesFor(MinionId minion, Player viewer) {
        Lines values = lines.get(minion);
        if (values == null) {
            return List.of(Component.empty());
        }
        List<Component> drawnLines = new ArrayList<>();
        for (String key : settings.get().hologram().lines()) {
            drawnLines.add(render(viewer, key, values, minion));
        }
        talkOf(minion).ifPresent(said -> drawnLines.add(messages.render(viewer, keyOf(said))));
        return drawnLines.isEmpty() ? List.of(Component.empty()) : drawnLines;
    }

    private Component render(Player viewer, String key, Lines values, MinionId minion) {
        String statusPath = "minion.status." + status.pathOf(minion);
        return messages.render(
                viewer,
                keyOf(key),
                Text.placeholder("name", nameOf(values, viewer)),
                Text.placeholder(Tokens.LEVEL, String.valueOf(values.level())),
                Text.component("status", messages.render(viewer, keyOf(statusPath))),
                Text.placeholder("used", String.valueOf(values.used())),
                Text.placeholder("capacity", String.valueOf(values.capacity())));
    }

    private static MessageKey keyOf(String line) {
        String path = line.startsWith("@") ? line.substring(1) : line;
        return MessageKey.of(path, path);
    }

    private Optional<String> talkOf(MinionId minion) {
        Talk said = talking.get(minion);
        if (said == null || System.currentTimeMillis() - said.saidAt() > TALK_LENGTH.toMillis()) {
            return Optional.empty();
        }
        return Optional.of(said.key());
    }

    private String nameOf(Lines values, Player viewer) {
        if (!values.name().isBlank()) {
            return values.name();
        }
        return types.get()
                .byId(values.type())
                .map(type -> type.displayName(messages.localeOf(viewer), java.util.Locale.ENGLISH))
                .orElseGet(() -> values.type().value());
    }

    private record Lines(String name, com.uxplima.minions.domain.MinionTypeId type, int level, int used, int capacity) {

        private Lines {
            Objects.requireNonNull(name, "name");
        }
    }

    private record Talk(String key, long saidAt) {

        private Talk {
            Objects.requireNonNull(key, "key");
        }
    }
}
