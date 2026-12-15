package com.uxplima.minions.adapter.inbound.gui.view;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.minions.adapter.inbound.gui.MenuPurse;
import com.uxplima.minions.adapter.outbound.Words;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.message.Tokens;
import com.uxplima.minions.application.port.Permissions;
import com.uxplima.minions.application.work.MinionStatus;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionName;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.economy.Amounts;
import com.uxplima.minions.domain.fuel.FuelTier;
import com.uxplima.minions.domain.skin.Skin;
import com.uxplima.minions.domain.skin.Skins;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class MenuValues {

    public static final java.util.Set<String> WRITTEN_VALUES = java.util.Set.of("material-name");

    private static final String PENDING = "@menu.pending";

    private static final String FALLBACK_ICON = "ARMOR_STAND";

    private static final String FACING = "@menu.facing.";

    private static final String DESTINATION = "@menu.destination.";

    private final MenuSnapshots snapshots;

    private final Words words;

    private final Supplier<MinionTypes> types;

    private final MinionStatus status;

    private final Permissions permissions;

    private final StorageModes modes;

    private final Server server;

    private final Supplier<Skins> skins;

    public MenuValues(
            MenuBindings bindings,
            MenuSnapshots snapshots,
            Words words,
            Supplier<MinionTypes> types,
            MinionStatus status,
            Permissions permissions,
            StorageModes modes,
            Server server,
            Supplier<Skins> skins,
            MenuPurse purse) {
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
        this.words = Objects.requireNonNull(words, "words");
        this.types = Objects.requireNonNull(types, "types");
        this.status = Objects.requireNonNull(status, "status");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.modes = Objects.requireNonNull(modes, "modes");
        this.server = Objects.requireNonNull(server, "server");
        this.skins = Objects.requireNonNull(skins, "skins");
        Objects.requireNonNull(purse, "purse");

        Objects.requireNonNull(bindings, "bindings");
        registerMinion(bindings);
        registerStored(bindings);
        registerRows(bindings);

        bindings.condition(
                "minions:permission",
                (context, args) -> permissions.has(context.viewer().getUniqueId(), args.getOrDefault("value", "")));
        bindings.condition(
                "minions:money", (context, args) -> purse.canAfford(context.viewer(), args.getOrDefault("value", "")));
    }

    private void registerMinion(MenuBindings bindings) {
        bindings.placeholder("name", this::nameOf);
        bindings.placeholder("type", this::typeOf);
        bindings.placeholder(Tokens.LEVEL, context -> about(context, minion -> String.valueOf(minion.level())));
        bindings.placeholder("next", context -> about(context, minion -> String.valueOf(minion.level() + 1)));
        bindings.placeholder("status", this::statusOf);
        bindings.placeholder(
                "world", context -> about(context, minion -> minion.position().world()));
        bindings.placeholder("facing", this::facingOf);
        bindings.placeholder("destination", this::destinationOf);
        bindings.placeholder(
                "fuel",
                context -> about(context, minion -> String.valueOf(minion.fuel().remainingActions())));
        bindings.placeholder("skin", this::skinOf);
        bindings.placeholder(
                "id", context -> about(context, minion -> minion.id().toString().substring(0, 8)));
        bindings.placeholder("minion_icon", this::iconOf);
        bindings.placeholder(
                "interval", context -> ofLevel(context, 0, level -> String.valueOf(level.actionIntervalTicks())));
        bindings.placeholder("range", context -> ofLevel(context, 0, level -> String.valueOf(level.range())));
        bindings.placeholder("storage", context -> ofLevel(context, 0, level -> String.valueOf(level.storageSlots())));
        bindings.placeholder(
                "next-interval", context -> ofLevel(context, 1, level -> String.valueOf(level.actionIntervalTicks())));
        bindings.placeholder("next-range", context -> ofLevel(context, 1, level -> String.valueOf(level.range())));
        bindings.placeholder(
                "next-storage", context -> ofLevel(context, 1, level -> String.valueOf(level.storageSlots())));
    }

    private void registerStored(MenuBindings bindings) {
        bindings.placeholder(
                "used",
                context -> held(context, held -> String.valueOf(held.stock().usedSlots())));
        bindings.placeholder(
                "capacity",
                context -> held(context, held -> String.valueOf(held.stock().capacitySlots())));
        bindings.placeholder("banked", context -> held(context, held -> Amounts.of(held.banked())));
        bindings.placeholder("earnings", context -> held(context, held -> Amounts.of(held.earnings())));
        bindings.placeholder("tool-left", this::toolLeftOf);
        bindings.placeholder("collected", this::collectedOf);
        bindings.placeholder("storage-mode", this::rowModeOf);
        bindings.placeholder("storage-order", this::rowOrderOf);
    }

    private void registerRows(MenuBindings bindings) {
        bindings.placeholder("material", this::materialOf);
        bindings.placeholder("material-name", this::materialNameOf);
        bindings.placeholder(
                "amount",
                context -> rowOf(context, StockItem.class)
                        .map(item -> String.valueOf(item.amount()))
                        .orElse(""));
        bindings.placeholder(
                "speed",
                context -> rowOf(context, FuelTier.class)
                        .map(tier -> tier.speedPercent() + "%")
                        .orElse(""));
        bindings.placeholder("actions", this::actionsOf);
        bindings.placeholder("locked", this::lockedOf);
        bindings.placeholder("player", this::playerOf);
        bindings.placeholder(
                "requirement", context -> rowOf(context, String.class).orElse(""));
    }

    private String nameOf(MenuContext context) {
        Optional<Minion> minion = minionOf(context);
        if (minion.isEmpty()) {
            return pending(context);
        }
        return minion.get().name().map(MinionName::value).orElseGet(() -> typeOf(context));
    }

    private String typeOf(MenuContext context) {
        Optional<MinionType> row = rowOf(context, MinionType.class);
        if (row.isPresent()) {
            return words.nameOf(context.viewer(), row.get());
        }
        Optional<Minion> minion = minionOf(context);
        if (minion.isEmpty()) {
            return pending(context);
        }
        return types.get()
                .byId(minion.get().type())
                .map(type -> words.nameOf(context.viewer(), type))
                .orElseGet(() -> minion.get().type().value());
    }

    private String statusOf(MenuContext context) {
        Optional<MinionId> id = idOf(context);
        if (id.isEmpty()) {
            return pending(context);
        }
        return words.of(context.viewer(), "@minion.status." + status.pathOf(id.get()));
    }

    private String iconOf(MenuContext context) {
        Optional<MinionType> row = rowOf(context, MinionType.class);
        if (row.isPresent()) {
            return row.get().icon();
        }
        return minionOf(context)
                .flatMap(minion -> types.get().byId(minion.type()))
                .map(MinionType::icon)
                .orElse(FALLBACK_ICON);
    }

    private String actionsOf(MenuContext context) {
        Optional<FuelTier> tier = rowOf(context, FuelTier.class);
        if (tier.isPresent()) {
            return String.valueOf(tier.get().actions());
        }
        return about(context, minion -> String.valueOf(minion.actionsPerformed()));
    }

    private String facingOf(MenuContext context) {
        return about(
                context,
                minion -> words.of(context.viewer(), FACING + minion.facing().id()));
    }

    private String destinationOf(MenuContext context) {
        return about(
                context,
                minion -> words.of(
                        context.viewer(), DESTINATION + minion.destination().id()));
    }

    private String skinOf(MenuContext context) {
        Optional<Skin> row = rowOf(context, Skin.class);
        if (row.isPresent()) {
            return words.nameOf(context.viewer(), row.get());
        }
        return about(
                context,
                minion -> skins.get()
                        .byId(minion.skin())
                        .map(suit -> words.nameOf(context.viewer(), suit))
                        .orElseGet(minion::skin));
    }

    private String lockedOf(MenuContext context) {
        Optional<Skin> row = rowOf(context, Skin.class);
        if (row.isEmpty()) {
            return "";
        }
        boolean open = row.get().isFree()
                || permissions.has(context.viewer().getUniqueId(), row.get().permission());
        return words.of(context.viewer(), open ? "@menu.skin.open" : "@menu.skin.closed");
    }

    private String collectedOf(MenuContext context) {
        Optional<StockItem> row = rowOf(context, StockItem.class);
        if (row.isEmpty()) {
            return "";
        }
        return held(
                context,
                snapshot -> words.of(
                        context.viewer(),
                        snapshot.filter().accepts(row.get().material())
                                ? "@menu.storage.collecting"
                                : "@menu.storage.refused"));
    }

    private String toolLeftOf(MenuContext context) {
        Optional<MinionSnapshot> snapshot = snapshotOf(context);
        if (snapshot.isEmpty()) {
            return pending(context);
        }
        return snapshot.get().wearsATool() ? String.valueOf(snapshot.get().toolLeft()) : "";
    }

    private String rowModeOf(MenuContext context) {
        return words.of(
                context.viewer(),
                "@menu.storage.mode." + modes.of(context.viewer().getUniqueId()).id());
    }

    private String rowOrderOf(MenuContext context) {
        return words.of(
                context.viewer(),
                "@menu.storage.sort."
                        + modes.orderOf(context.viewer().getUniqueId()).id());
    }

    private String playerOf(MenuContext context) {
        Optional<UUID> row = rowOf(context, UUID.class);
        if (row.isPresent()) {
            return nameOf(row.get());
        }
        return context.subjectRaw()
                .filter(UUID.class::isInstance)
                .map(UUID.class::cast)
                .map(this::nameOf)
                .orElse("");
    }

    private String materialNameOf(MenuContext context) {
        return words.vanilla(context.viewer(), materialOf(context));
    }

    private String materialOf(MenuContext context) {
        Optional<StockItem> held = rowOf(context, StockItem.class);
        if (held.isPresent()) {
            return held.get().material();
        }
        return rowOf(context, FuelTier.class).map(FuelTier::item).orElse("");
    }

    private String nameOf(UUID player) {
        Player online = server.getPlayer(player);
        return online == null ? player.toString() : online.getName();
    }

    private String about(MenuContext context, Function<Minion, String> value) {
        return minionOf(context).map(value).orElseGet(() -> pending(context));
    }

    private String held(MenuContext context, Function<MinionSnapshot, String> value) {
        return snapshotOf(context).map(value).orElseGet(() -> pending(context));
    }

    private String ofLevel(MenuContext context, int step, Function<MinionLevel, String> value) {
        return minionOf(context)
                .flatMap(minion -> levelOf(minion, step))
                .map(value)
                .orElseGet(() -> pending(context));
    }

    private Optional<MinionLevel> levelOf(Minion minion, int step) {
        return types.get()
                .byId(minion.type())
                .map(type -> type.levels()
                        .at(Math.min(minion.level() + step, type.levels().top())));
    }

    private Optional<Minion> minionOf(MenuContext context) {
        Optional<Minion> row = rowOf(context, Minion.class);
        return row.isPresent() ? row : snapshotOf(context).map(MinionSnapshot::minion);
    }

    private Optional<MinionSnapshot> snapshotOf(MenuContext context) {
        return idOf(context).flatMap(snapshots::of);
    }

    private static Optional<MinionId> idOf(MenuContext context) {
        Optional<Minion> row = rowOf(context, Minion.class);
        if (row.isPresent()) {
            return row.map(Minion::id);
        }
        return context.subjectRaw().filter(MinionId.class::isInstance).map(MinionId.class::cast);
    }

    private static <R> Optional<R> rowOf(MenuContext context, Class<R> kind) {
        return context.entry().filter(kind::isInstance).map(kind::cast);
    }

    private String pending(MenuContext context) {
        return words.of(context.viewer(), PENDING);
    }
}
