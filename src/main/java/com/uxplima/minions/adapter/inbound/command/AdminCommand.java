package com.uxplima.minions.adapter.inbound.command;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;

import com.uxplima.minions.adapter.inbound.HandsOver;
import com.uxplima.minions.adapter.inbound.gui.MinionMenu;
import com.uxplima.minions.adapter.inbound.gui.TypeEditor;
import com.uxplima.minions.adapter.outbound.MinionItems;
import com.uxplima.minions.adapter.outbound.PluginSettings;
import com.uxplima.minions.adapter.outbound.migrate.MigrationReport;
import com.uxplima.minions.adapter.outbound.migrate.Migrations;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.message.Tokens;
import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.MinionView;
import com.uxplima.minions.application.port.SlotGrants;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Facing;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmminions", description = "Administer the minions")
public final class AdminCommand {

    public static final String KEY = "uxmminions";

    private final PluginSettings settings;

    private final Messages messages;

    private final String version;

    private final Server server;

    private final MinionMenu menu;

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final MinionItems items;

    private final MinionView view;

    private final SlotGrants grants;

    @Nullable private final TypeEditor editor;

    private final AuditTrail audit;

    private final EarningsReport earnings;

    private final Migrations migrations;

    private final Path dataFolder;

    private final CommandLane lane;

    private final Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health;

    private static final List<Keys> NEEDS_A_RESTART = List.of(
            Keys.RESTART_STORAGE,
            Keys.RESTART_COMMANDS,
            Keys.RESTART_TIMERS,
            Keys.RESTART_PRICES,
            Keys.RESTART_CLAIMS,
            Keys.RESTART_LEDGER);

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            String version,
            Server server,
            MinionMenu menu,
            MinionRepository minions,
            Supplier<MinionTypes> types,
            MinionItems items,
            MinionView view,
            SlotGrants grants,
            AuditTrail audit,
            EarningsReport earnings,
            Migrations migrations,
            Path dataFolder,
            @Nullable TypeEditor editor,
            CommandLane lane,
            Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.server = Objects.requireNonNull(server, "server");
        this.menu = Objects.requireNonNull(menu, "menu");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.items = Objects.requireNonNull(items, "items");
        this.view = Objects.requireNonNull(view, "view");
        this.grants = Objects.requireNonNull(grants, "grants");
        this.editor = Objects.requireNonNull(editor, "editor");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.earnings = Objects.requireNonNull(earnings, "earnings");
        this.migrations = Objects.requireNonNull(migrations, "migrations");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.health = Objects.requireNonNull(health, "health");
    }

    @Subcommand("")
    @Permission("uxmminions.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "give", fallbackName = "give", description = "Give a minion to a player, at a level")
    @Permission("uxmminions.admin.give")
    public void give(
            Sender sender,
            @Arg("player") Player target,
            @Arg("type") String type,
            @Arg(value = "level", optional = true, def = "1", min = 1) int level) {
        Optional<MinionType> found = CommandReads.typeOf(types, type);
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_TYPE, Text.placeholder("type", type));
            return;
        }
        MinionType chosen = found.get();
        int given = Math.max(1, Math.min(level, chosen.levels().top()));
        lane.toPlayer(target, () -> stowThenGive(sender, target, chosen, MinionId.fresh(), given));
    }

    private void stowThenGive(Sender sender, Player target, MinionType chosen, MinionId id, int given) {
        if (!HandsOver.roomFor(target)) {
            noRoom(sender, target);
            return;
        }
        BlockPosition standing = standingOf(target);
        UUID owner = target.getUniqueId();
        lane.post(() -> {
            stow(owner, chosen, id, standing, given);
            lane.toPlayer(target, () -> target.getInventory().addItem(items.of(target, chosen, id)));
            lane.toSender(
                    sender,
                    () -> messages.send(
                            sender.bukkit(),
                            Keys.ADMIN_GIVEN,
                            Text.placeholder("player", target.getName()),
                            Text.placeholder("type", chosen.id().value()),
                            Text.placeholder(Tokens.LEVEL, String.valueOf(given))));
        });
    }

    private void noRoom(Sender sender, Player target) {
        messages.send(sender.bukkit(), Keys.ADMIN_NO_ROOM, Text.placeholder("player", target.getName()));
    }

    private void stow(UUID owner, MinionType chosen, MinionId id, BlockPosition standing, int given) {
        if (given <= 1) {
            return;
        }
        minions.putAway(Minion.placed(id, owner, chosen.id(), standing, Facing.NORTH, "default")
                .atLevel(given));
    }

    private static BlockPosition standingOf(Player target) {
        org.bukkit.Location where = Objects.requireNonNull(target.getLocation(), "location");
        return new BlockPosition(target.getWorld().getName(), where.getBlockX(), where.getBlockY(), where.getBlockZ());
    }

    @FromConfig(value = "find", fallbackName = "find", description = "Where one minion stands, by its stable id")
    @Permission("uxmminions.admin.find")
    public void find(Sender sender, @Arg("id") String id) {
        lane.reply(
                sender,
                () -> aboutMinion(id, minion -> Reply.of(Keys.ADMIN_FOUND, CommandReads.whereItStands(minion))));
    }

    @FromConfig(value = "open", fallbackName = "open", description = "Open one minion's panel from the operator's side")
    @Permission("uxmminions.admin.open")
    @PlayerOnly
    public void open(Sender sender, @Arg("id") String id) {
        Player player = CommandReads.player(sender);
        lane.offThread(
                sender,
                () -> CommandReads.parseId(id).flatMap(minions::byId).map(Minion::id),
                found -> found.ifPresentOrElse(
                        minion -> menu.openPanel(player, minion),
                        () -> messages.send(player, Keys.UNKNOWN_MINION, Text.placeholder("id", id))));
    }

    @FromConfig(value = "minions", fallbackName = "minions", description = "Browse another player's minions")
    @Permission("uxmminions.admin.minions")
    @PlayerOnly
    public void adminMinions(Sender sender, @Arg("player") Player target) {
        menu.openAdmin(CommandReads.player(sender), target.getUniqueId());
    }

    @FromConfig(value = "remove", fallbackName = "remove", description = "Take one minion away")
    @Permission("uxmminions.admin.remove")
    public void remove(Sender sender, @Arg("id") String id) {
        UUID actor = actorOf(sender);
        lane.offThread(sender, () -> removeNow(id, actor), removed -> answerRemove(sender, id, removed));
    }

    private Optional<MinionId> removeNow(String id, UUID actor) {
        Optional<Minion> found = CommandReads.parseId(id).flatMap(minions::byId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        MinionId gone = found.get().id();
        minions.remove(gone);
        audit.record(AuditTrail.Kind.BREAK, gone, actor, "removed by an operator");
        return Optional.of(gone);
    }

    private void answerRemove(Sender sender, String id, Optional<MinionId> removed) {
        if (removed.isEmpty()) {
            messages.send(sender.bukkit(), Keys.UNKNOWN_MINION, Text.placeholder("id", id));
            return;
        }
        view.forget(removed.get());
        messages.send(
                sender.bukkit(),
                Keys.ADMIN_REMOVED,
                Text.placeholder("id", removed.get().toString()));
    }

    @FromConfig(
            value = "restore",
            fallbackName = "restore",
            description = "Give one minion back to its owner as an item")
    @Permission("uxmminions.admin.restore")
    public void restore(Sender sender, @Arg("id") String id) {
        UUID actor = actorOf(sender);
        lane.offThread(sender, () -> restoreNow(id, actor), restored -> answerRestore(sender, id, restored));
    }

    private Restored restoreNow(String id, UUID actor) {
        Optional<Minion> found = CommandReads.parseId(id).flatMap(minions::byId);
        if (found.isEmpty()) {
            return new Restored.Unknown();
        }
        Minion minion = found.get();
        Player owner = server.getPlayer(minion.owner());
        if (owner == null) {
            return new Restored.NoOwner(minion.owner());
        }
        Optional<MinionType> type = types.get().byId(minion.type());
        if (type.isEmpty()) {
            return new Restored.NoType(minion.type().value());
        }
        minions.putAway(minion);
        audit.record(AuditTrail.Kind.RESTORE, minion.id(), actor, "restored to its owner");
        return new Restored.Done(minion.id(), type.get(), owner);
    }

    private void answerRestore(Sender sender, String id, Restored restored) {
        switch (restored) {
            case Restored.Done done -> {
                view.forget(done.minion());
                lane.toPlayer(done.owner(), () -> {
                    if (!HandsOver.roomFor(done.owner())) {
                        lane.toSender(sender, () -> noRoom(sender, done.owner()));
                        return;
                    }
                    done.owner().getInventory().addItem(items.of(done.owner(), done.type(), done.minion()));
                    lane.toSender(
                            sender,
                            () -> messages.send(
                                    sender.bukkit(),
                                    Keys.ADMIN_RESTORED,
                                    Text.placeholder("id", done.minion().toString()),
                                    Text.placeholder("player", done.owner().getName())));
                });
            }
            case Restored.NoOwner offline ->
                messages.send(
                        sender.bukkit(),
                        Keys.UNKNOWN_PLAYER,
                        Text.placeholder("player", offline.owner().toString()));
            case Restored.NoType missing ->
                messages.send(sender.bukkit(), Keys.UNKNOWN_TYPE, Text.placeholder("type", missing.type()));
            case Restored.Unknown ignored ->
                messages.send(sender.bukkit(), Keys.UNKNOWN_MINION, Text.placeholder("id", id));
        }
    }

    private sealed interface Restored {

        record Done(MinionId minion, MinionType type, Player owner) implements Restored {}

        record Unknown() implements Restored {}

        record NoOwner(UUID owner) implements Restored {}

        record NoType(String type) implements Restored {}
    }

    @FromConfig(
            value = "slots",
            fallbackName = "slots",
            description = "Grant one player extra minion slots, on top of the total")
    @Permission("uxmminions.admin.slots")
    public void slots(Sender sender, @Arg("player") Player target, @Arg("amount") int amount) {
        UUID who = target.getUniqueId();
        String name = target.getName();
        int granted = Math.max(0, amount);
        lane.reply(sender, () -> grantNow(who, name, granted));
    }

    private Reply grantNow(UUID target, String name, int amount) {
        grants.grant(target, amount);
        return Reply.of(
                Keys.GRANTED, Text.placeholder("player", name), Text.placeholder("amount", String.valueOf(amount)));
    }

    @FromConfig(
            value = "ledger",
            fallbackName = "ledger",
            description = "What one player's minions have paid them, or what one minion has paid its owner")
    @Permission("uxmminions.admin.ledger")
    public void adminLedger(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String who) {
        lane.reply(sender, () -> ledgerFor(sender.bukkit(), who));
    }

    private Reply ledgerFor(Audience reader, String who) {
        Optional<MinionId> id = CommandReads.parseId(who);
        if (id.isPresent()) {
            return earnings.forMinion(id.get());
        }
        OfflinePlayer target = server.getOfflinePlayer(who);
        if (target.getName() == null && !target.hasPlayedBefore()) {
            return Reply.of(Keys.UNKNOWN_PLAYER, Text.placeholder("player", who));
        }
        return earnings.forOwner(reader, target.getUniqueId());
    }

    @FromConfig(
            value = "migrate",
            fallbackName = "migrate",
            description = "Read another plugin's data and write our own rows")
    @Permission("uxmminions.admin.migrate")
    public void migrate(
            Sender sender, @Arg("from") String from, @Arg(value = "source", optional = true, def = "") String source) {
        lane.reply(sender, () -> migrateNow(from, source));
    }

    private Reply migrateNow(String from, String source) {
        Path plugins = dataFolder.getParent() == null ? dataFolder : dataFolder.getParent();
        MigrationReport report =
                switch (from.trim().toLowerCase(Locale.ROOT)) {
                    case "jetsminions" -> migrations.fromJetsMinions(plugins, source);
                    case "litminions" -> migrations.fromLitMinions(plugins, source);
                    default -> null;
                };
        if (report == null) {
            return Reply.of(Keys.ADMIN_NO_MIGRATION, Text.placeholder("source", from));
        }
        if (!report.foundSomething()) {
            Reply nothing = Reply.of(Keys.ADMIN_NO_MIGRATION, Text.placeholder("source", from));
            for (String where : report.looked()) {
                nothing = nothing.and(Keys.ADMIN_MIGRATION_LOOKED, Text.placeholder("where", where));
            }
            return nothing;
        }
        return carried(report, from);
    }

    private static Reply carried(MigrationReport report, String from) {
        Reply done = Reply.of(
                Keys.ADMIN_MIGRATED,
                Text.placeholder("count", String.valueOf(report.written())),
                Text.placeholder("source", from));
        if (report.skipped() > 0) {
            done = done.and(Keys.ADMIN_MIGRATION_SKIPPED, Text.placeholder("count", String.valueOf(report.skipped())));
        }
        for (String left : report.notCarried()) {
            done = done.and(Keys.ADMIN_MIGRATION_LEFT, Text.placeholder("what", left));
        }
        return done;
    }

    @FromConfig(value = "editor", fallbackName = "editor", description = "Open the in game editor")
    @Permission("uxmminions.admin.editor")
    @PlayerOnly
    public void editor(Sender sender) {
        if (editor == null) {
            messages.send(sender.bukkit(), Keys.EDITOR_OFF);
            return;
        }
        editor.open(CommandReads.player(sender));
    }

    @FromConfig(
            value = "reload",
            fallbackName = "reload",
            description = "Re-read every file, and say what that changed")
    @Permission("uxmminions.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
        messages.send(
                sender.bukkit(),
                Keys.RELOAD_READ,
                Text.placeholder("types", String.valueOf(types.get().size())),
                Text.placeholder("fuel", String.valueOf(menu.tiers().size())),
                Text.placeholder("skins", String.valueOf(menu.suits().size())),
                Text.placeholder("menus", String.valueOf(menu.windows())));
        messages.send(sender.bukkit(), Keys.RESTART_NEEDED);
        for (Keys part : NEEDS_A_RESTART) {
            messages.send(sender.bukkit(), part);
        }
    }

    @FromConfig(
            value = "doctor",
            fallbackName = "doctor",
            description = "Say how this plugin is, in one line per thing that can be wrong")
    @Permission("uxmminions.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        lane.reply(sender, () -> said(HealthReport.run(health.get())));
    }

    private Reply said(HealthReport report) {
        Reply lines = Reply.nothing();
        for (HealthReport.Entry entry : report.entries()) {
            lines = lines.and(
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.placeholder("check", entry.name()),
                    Text.placeholder("said", entry.result().message()));
        }
        return lines.and(report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Read the version this server runs")
    @Permission("uxmminions.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    private Reply aboutMinion(String id, Function<Minion, Reply> then) {
        return CommandReads.parseId(id)
                .flatMap(minions::byId)
                .map(then)
                .orElseGet(() -> Reply.of(Keys.UNKNOWN_MINION, Text.placeholder("id", id)));
    }

    private static UUID actorOf(Sender sender) {
        return sender.bukkit() instanceof Player player ? player.getUniqueId() : new UUID(0L, 0L);
    }
}
