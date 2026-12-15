package com.uxplima.minions.adapter.inbound.gui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.minions.adapter.outbound.PluginSettings;
import com.uxplima.minions.adapter.outbound.Words;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.message.Tokens;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.MinionView;
import com.uxplima.minions.application.port.Permissions;
import com.uxplima.minions.application.upgrade.UpgradeMinion;
import com.uxplima.minions.application.work.FuelPolicy;
import com.uxplima.minions.domain.Destination;
import com.uxplima.minions.domain.Facing;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.fuel.FuelTier;
import com.uxplima.minions.domain.skin.Skin;
import com.uxplima.minions.domain.skin.Skins;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.menu.spec.MenuSpecs;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class MinionMenu {

    private static final String FACING = "@menu.facing.";

    private static final String DESTINATION = "@menu.destination.";

    public static final String PANEL = "panel";

    public static final String LIST = "my-minions";

    public static final String STORAGE = "storage";

    public static final String UPGRADE = "upgrade";

    public static final String FUEL = "fuel";

    public static final String SKIN = "skin";

    public static final String TRUSTED = "trusted";

    public static final String STORE = "store";

    public static final String ADMIN = "admin";

    public static final String POCKET = "pocket";

    public static final String PICKUP = "pickup";

    public static final String EDITOR = "editor";

    private static final List<String> WINDOWS =
            List.of(PANEL, LIST, STORAGE, UPGRADE, FUEL, SKIN, TRUSTED, STORE, ADMIN, POCKET, PICKUP);

    private sealed interface Turn {

        record Turned(Minion minion) implements Turn {}

        record Taken(MinionId by) implements Turn {}

        record Nothing() implements Turn {}
    }

    private final Menus menus;

    private final Path dataFolder;

    private final Log log;

    private final Messages messages;

    private final Words words;

    private final MinionRepository minions;

    private final MinionView view;

    private final UpgradeMinion upgrades;

    private final Permissions permissions;

    private final PluginSettings settings;

    private final Supplier<FuelPolicy> fuel;

    private final Supplier<Skins> skins;

    private final MenuSweep sweep;

    private final ClickLane lane;

    private final OutcomeMoments chimes;

    public MinionMenu(
            MenuBindings bindings,
            Menus menus,
            Path dataFolder,
            Log log,
            Messages messages,
            Words words,
            MinionRepository minions,
            MinionView view,
            UpgradeMinion upgrades,
            Permissions permissions,
            PluginSettings settings,
            OutcomeMoments chimes,
            Supplier<FuelPolicy> fuel,
            Supplier<Skins> skins,
            MenuSweep sweep,
            ClickLane lane) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.log = Objects.requireNonNull(log, "log");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.words = Objects.requireNonNull(words, "words");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.view = Objects.requireNonNull(view, "view");
        this.upgrades = Objects.requireNonNull(upgrades, "upgrades");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.chimes = Objects.requireNonNull(chimes, "chimes");
        this.fuel = Objects.requireNonNull(fuel, "fuel");
        this.skins = Objects.requireNonNull(skins, "skins");
        this.sweep = Objects.requireNonNull(sweep, "sweep");
        this.lane = Objects.requireNonNull(lane, "lane");

        Objects.requireNonNull(bindings, "bindings");
        register(bindings);
        reload();
    }

    public void reload() {
        read(PANEL, "menus/panel.conf", 5);
        read(LIST, "menus/my-minions.conf", 6);
        read(STORAGE, "menus/storage.conf", 6);
        read(UPGRADE, "menus/upgrade.conf", 5);
        read(FUEL, "menus/fuel.conf", 4);
        read(SKIN, "menus/skin.conf", 5);
        read(TRUSTED, "menus/trusted.conf", 4);
        read(STORE, "menus/store.conf", 5);
        read(ADMIN, "menus/admin.conf", 6);
        read(POCKET, "menus/pocket.conf", 5);
        read(PICKUP, "menus/pickup.conf", 3);
    }

    public int registered() {
        return (int) WINDOWS.stream()
                .filter(id -> menus.registeredSpec(id).isPresent())
                .count();
    }

    public List<String> problems(MenuBindings bindings) {
        Objects.requireNonNull(bindings, "bindings");
        List<MenuSpec> specs = new ArrayList<>();
        for (String id : WINDOWS) {
            menus.registeredSpec(id).ifPresent(specs::add);
        }
        return bindings.validate(specs);
    }

    public void openList(Player viewer) {
        show(viewer, LIST, null);
    }

    public void openPanel(Player viewer, MinionId minion) {
        show(viewer, PANEL, minion);
    }

    public void openAdmin(Player viewer, UUID owner) {
        show(viewer, ADMIN, owner);
    }

    public boolean exists() {
        return menus.registeredSpec(PANEL).isPresent();
    }

    private void register(MenuBindings bindings) {
        bindings.action("minions:open", context -> openPanel(context.player(), subjectOf(context.context())));
        bindings.action("minions:panel", context -> openPanel(context.player(), subjectOf(context.context())));
        bindings.action("minions:storage", context -> show(context.player(), STORAGE, subjectOf(context.context())));
        bindings.action("minions:upgrade", context -> show(context.player(), UPGRADE, subjectOf(context.context())));
        bindings.action("minions:fuel", context -> show(context.player(), FUEL, subjectOf(context.context())));
        bindings.action("minions:skin", context -> show(context.player(), SKIN, subjectOf(context.context())));
        bindings.action("minions:trust", context -> show(context.player(), TRUSTED, subjectOf(context.context())));
        bindings.action("minions:pickup", context -> show(context.player(), PICKUP, subjectOf(context.context())));
        bindings.action("minions:rotate-right", context -> turn(context, true));
        bindings.action("minions:rotate-left", context -> turn(context, false));
        bindings.action("minions:face", this::face);
        bindings.action("minions:destination", this::cycleDestination);
        bindings.action("minions:buy-level", this::buyLevel);
        bindings.action("minions:wear", this::wear);
    }

    private void read(String id, String resource, int rows) {
        if (!Files.isRegularFile(dataFolder.resolve(resource))) {
            menus.unregisterSpec(id);
            return;
        }
        menus.registerSpec(id, MenuSpecs.loadOrBundled(resource, dataFolder, rows, log));
    }

    private void show(Player viewer, String menu, @Nullable Object subject) {
        Objects.requireNonNull(viewer, "viewer");
        if (menus.registeredSpec(menu).isEmpty()) {
            say(viewer, Keys.MENU_MISSING, Text.placeholder("menu", menu));
            return;
        }
        sweep.before(subject, () -> menus.open(viewer, menu, subject));
    }

    private void turn(MenuActionContext context, boolean clockwise) {
        point(context, facing -> clockwise ? facing.right() : facing.left());
    }

    private void face(MenuActionContext context) {
        Facing wanted;
        try {
            wanted = Facing.parse(context.arg());
        } catch (IllegalArgumentException notADirection) {
            log.warn("the panel names a direction this plugin does not have: {}", context.arg());
            return;
        }
        point(context, facing -> wanted);
    }

    private void point(MenuActionContext context, UnaryOperator<Facing> wanted) {
        Player player = context.player();
        MinionId id = subjectOf(context.context());
        lane.offThread(player, () -> pointNow(id, wanted), outcome -> sayTurn(player, outcome));
    }

    private Turn pointNow(MinionId id, UnaryOperator<Facing> wanted) {
        Optional<Minion> found = minions.byId(id);
        if (found.isEmpty()) {
            return new Turn.Nothing();
        }
        Minion minion = found.get();
        Facing to = wanted.apply(minion.facing());
        if (to == minion.facing()) {
            return new Turn.Nothing();
        }
        Optional<Minion> already = minions.facing(minion.position().step(to));
        if (already.isPresent()) {
            return new Turn.Taken(already.get().id());
        }
        Minion turned = minion.facing(to);
        minions.save(turned);
        return new Turn.Turned(turned);
    }

    private void sayTurn(Player player, Turn outcome) {
        switch (outcome) {
            case Turn.Turned turned -> {
                view.refresh(turned.minion());
                say(
                        player,
                        Keys.TURNED,
                        Text.placeholder(
                                "facing",
                                words.of(
                                        player,
                                        FACING + turned.minion().facing().id())));
            }
            case Turn.Taken taken -> say(player, Keys.BLOCK_TAKEN);
            case Turn.Nothing ignored -> {}
        }
    }

    private void cycleDestination(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subjectOf(context.context());
        lane.offThread(
                player,
                () -> sendToNext(id),
                moved -> moved.ifPresentOrElse(
                        next -> say(
                                player,
                                Keys.DESTINATION_SET,
                                Text.placeholder("destination", words.of(player, DESTINATION + next))),
                        () -> say(player, Keys.DESTINATION_REFUSED)));
    }

    private Optional<String> sendToNext(MinionId id) {
        Optional<Minion> found = minions.byId(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Minion minion = found.get();
        Destination next = minion.destination();
        for (int step = 1; step <= Destination.count(); step++) {
            next = next.next();
            PluginSettings.DestinationSetting rule = settings.current().destination(next);
            if (!rule.enabled()) {
                continue;
            }
            if (!rule.isFree() && !permissions.has(minion.owner(), rule.permission())) {
                continue;
            }
            minions.save(minion.sendingTo(next, minion.linkedContainer().orElse(null)));
            return Optional.of(next.id());
        }
        return Optional.empty();
    }

    private void buyLevel(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subjectOf(context.context());
        lane.offThread(
                player,
                () -> minions.byId(id),
                found -> found.ifPresentOrElse(
                        minion -> sayUpgrade(player, id, upgrades.upgrade(minion)),
                        () -> say(player, Keys.UNKNOWN_MINION, Text.placeholder("id", id.toString()))));
    }

    private void sayUpgrade(Player player, MinionId id, UpgradeMinion.Result result) {
        switch (result) {
            case UpgradeMinion.Result.Upgraded raised -> {
                view.refresh(raised.minion());
                say(player, Keys.UPGRADED, Text.placeholder(Tokens.LEVEL, String.valueOf(raised.to())));
            }
            case UpgradeMinion.Result.AtTop ignored -> say(player, Keys.AT_TOP);
            case UpgradeMinion.Result.Missing missing ->
                player.sendMessage(Text.mini(words.coloured(player, missing.message())));
            case UpgradeMinion.Result.NotPaid ignored -> say(player, Keys.NOT_PAID);
            case UpgradeMinion.Result.Unknown ignored ->
                say(player, Keys.UNKNOWN_MINION, Text.placeholder("id", id.toString()));
        }
    }

    private void wear(MenuActionContext context) {
        Player player = context.player();
        Skin skin = context.context().entry(Skin.class);
        if (!skin.isFree() && !permissions.has(player.getUniqueId(), skin.permission())) {
            say(player, Keys.SKIN_LOCKED);
            return;
        }
        MinionId id = subjectOf(context.context());
        lane.offThread(
                player,
                () -> dress(id, skin.id()),
                dressed -> dressed.ifPresent(minion -> {
                    view.refresh(minion);
                    say(player, Keys.SKIN_WORN, Text.placeholder("skin", words.nameOf(player, skin)));
                }));
    }

    private Optional<Minion> dress(MinionId id, String skin) {
        return minions.byId(id).map(minion -> {
            Minion dressed = minion.wearing(skin);
            minions.save(dressed);
            return dressed;
        });
    }

    public MinionId subjectOf(MenuContext context) {
        Objects.requireNonNull(context, "context");
        Optional<Minion> row = context.entry().filter(Minion.class::isInstance).map(Minion.class::cast);
        return row.map(Minion::id).orElseGet(() -> context.subject(MinionId.class));
    }

    public List<FuelTier> tiers() {
        return fuel.get().tiers().tiers();
    }

    public List<Skin> suits() {
        return skins.get().all();
    }

    public int windows() {
        int found = 0;
        for (String id : WINDOWS) {
            if (menus.registeredSpec(id).isPresent()) {
                found++;
            }
        }
        return found;
    }

    private void say(Player player, Keys key, TagResolver... resolvers) {
        messages.send(player, key, resolvers);
        chimes.forKey(player, key);
    }
}
