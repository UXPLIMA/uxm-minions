package com.uxplima.minions.adapter.inbound.gui;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.minions.adapter.inbound.HandsOver;
import com.uxplima.minions.adapter.inbound.gui.view.StorageModes;
import com.uxplima.minions.adapter.outbound.MinionItems;
import com.uxplima.minions.adapter.outbound.PluginSettings;
import com.uxplima.minions.adapter.outbound.tool.ToolItems;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.application.port.Bank;
import com.uxplima.minions.application.port.GivenTools;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.MinionView;
import com.uxplima.minions.application.port.Payouts;
import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.application.port.TrustList;
import com.uxplima.minions.application.work.FuelPolicy;
import com.uxplima.minions.application.work.ToolPolicy;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.economy.Amounts;
import com.uxplima.minions.domain.fuel.FuelTier;
import com.uxplima.minions.domain.stock.Stock;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.minions.domain.stock.StockOrder;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class MinionClicks {

    private sealed interface PickUp {

        record Taken(MinionType type, MinionId minion) implements PickUp {}

        record NotYours() implements PickUp {}

        record NoType(String type) implements PickUp {}

        record Gone() implements PickUp {}
    }

    private sealed interface Collected {

        record Paid(double amount) implements Collected {}

        record Empty() implements Collected {}

        record Refused() implements Collected {}

        record NotYours() implements Collected {}
    }

    private record Worn(Minion minion, MinionLevel level, int used, GivenTools.Given given) {}

    private sealed interface Trip {

        record Ready(Location beside) implements Trip {}

        record Poor() implements Trip {}

        record Nowhere() implements Trip {}
    }

    private final Server server;

    private final Messages messages;

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final StockRepository stocks;

    private final TrustList trust;

    private final MinionItems items;

    private final MinionView view;

    private final Payouts payouts;

    private final AuditTrail audit;

    private final PluginSettings settings;

    private final Supplier<FuelPolicy> fuel;

    private final Function<MenuContext, MinionId> subject;

    private final Menus menus;

    private final StorageModes modes;

    private final MenuSweep sweep;

    private final ClickLane lane;

    private final Bank bank;

    private final ToolPolicy tools;

    private final TeleportCooldown teleports = TeleportCooldown.onTheWallClock();

    private final OutcomeMoments chimes;

    private final MenuPurse purse;

    public MinionClicks(
            MenuBindings bindings,
            Menus menus,
            Server server,
            Messages messages,
            MinionRepository minions,
            Supplier<MinionTypes> types,
            StockRepository stocks,
            TrustList trust,
            MinionItems items,
            MinionView view,
            Payouts payouts,
            AuditTrail audit,
            PluginSettings settings,
            OutcomeMoments chimes,
            Supplier<FuelPolicy> fuel,
            Bank bank,
            ToolPolicy tools,
            StorageModes modes,
            MenuSweep sweep,
            ClickLane lane,
            MenuPurse purse,
            Function<MenuContext, MinionId> subject) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.server = Objects.requireNonNull(server, "server");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.stocks = Objects.requireNonNull(stocks, "stocks");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.items = Objects.requireNonNull(items, "items");
        this.view = Objects.requireNonNull(view, "view");
        this.payouts = Objects.requireNonNull(payouts, "payouts");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.chimes = Objects.requireNonNull(chimes, "chimes");
        this.fuel = Objects.requireNonNull(fuel, "fuel");
        this.bank = Objects.requireNonNull(bank, "bank");
        this.tools = Objects.requireNonNull(tools, "tools");
        this.modes = Objects.requireNonNull(modes, "modes");
        this.sweep = Objects.requireNonNull(sweep, "sweep");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.purse = Objects.requireNonNull(purse, "purse");
        this.subject = Objects.requireNonNull(subject, "subject");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("minions:pickup-confirm", this::pickUpAnswered);
        bindings.action("minions:take-out", this::takeOutOfThePocket);
        bindings.action("minions:storage-row", this::runRowMode);
        bindings.action("minions:storage-mode", this::cycleRowMode);
        bindings.action("minions:sort", this::sortStorage);
        bindings.action("minions:take-one", context -> take(context, 1));
        bindings.action("minions:take-all", context -> take(context, Integer.MAX_VALUE));
        bindings.action("minions:drop-all", this::takeEverything);
        bindings.action("minions:toggle-item", this::toggleCollect);
        bindings.action("minions:refuel", this::refuel);
        bindings.action("minions:teleport", this::teleport);
        bindings.action("minions:untrust", this::untrust);
        bindings.action("minions:buy", this::buyMinion);
        bindings.action("minions:admin-remove", this::adminRemove);
        bindings.action("minions:collect", this::collectBank);
        bindings.action("minions:tool", this::replaceTool);
    }

    private void pickUpAnswered(MenuActionContext context) {
        pickUp(context.player(), subject.apply(context.context()));
    }

    private void pickUp(Player player, MinionId minion) {
        if (!HandsOver.roomFor(player)) {
            say(player, Keys.NO_ROOM);
            return;
        }
        lane.offThread(player, () -> pickUpNow(player.getUniqueId(), minion), taken -> sayPickUp(player, taken));
    }

    private PickUp pickUpNow(UUID player, MinionId id) {
        Optional<Minion> found = minions.byId(id);
        if (found.isEmpty()) {
            return new PickUp.Gone();
        }
        Minion minion = found.get();
        if (!minion.owner().equals(player)) {
            return new PickUp.NotYours();
        }
        Optional<MinionType> type = types.get().byId(minion.type());
        if (type.isEmpty()) {
            return new PickUp.NoType(minion.type().value());
        }
        minions.putAway(minion);
        audit.record(AuditTrail.Kind.PICKUP, id, player, "picked up by its owner");
        return new PickUp.Taken(type.get(), id);
    }

    private void takeOutOfThePocket(MenuActionContext context) {
        Player player = context.player();
        Minion row = context.context().entry(Minion.class);
        if (!HandsOver.roomFor(player)) {
            say(player, Keys.NO_ROOM);
            return;
        }
        lane.offThread(player, () -> takeOutNow(row.id()), taken -> sayTakeOut(player, taken));
    }

    private PickUp takeOutNow(MinionId id) {
        Optional<Minion> kept = minions.takeOut(id);
        if (kept.isEmpty()) {
            return new PickUp.Gone();
        }
        Optional<MinionType> type = types.get().byId(kept.get().type());
        if (type.isEmpty()) {
            return new PickUp.NoType(kept.get().type().value());
        }
        return new PickUp.Taken(type.get(), id);
    }

    private void sayTakeOut(Player player, PickUp taken) {
        switch (taken) {
            case PickUp.Taken picked -> {
                player.getInventory().addItem(items.of(player, picked.type(), picked.minion()));
                say(player, Keys.TAKEN_OUT);
            }
            case PickUp.NoType missing -> say(player, Keys.UNKNOWN_TYPE, Text.placeholder("type", missing.type()));
            case PickUp.Gone ignored -> say(player, Keys.POCKET_EMPTY);
            case PickUp.NotYours ignored -> say(player, Keys.NOT_YOURS);
        }
    }

    private void sayPickUp(Player player, PickUp taken) {
        switch (taken) {
            case PickUp.Taken picked -> {
                view.forget(picked.minion());
                player.getInventory().addItem(items.of(player, picked.type(), picked.minion()));
                player.closeInventory();
                say(player, Keys.PICKED_UP);
            }
            case PickUp.NotYours ignored -> say(player, Keys.NOT_YOURS);
            case PickUp.NoType missing -> say(player, Keys.UNKNOWN_TYPE, Text.placeholder("type", missing.type()));
            case PickUp.Gone ignored -> {}
        }
    }

    private void runRowMode(MenuActionContext context) {
        switch (modes.of(context.player().getUniqueId())) {
            case TAKE_ONE -> take(context, 1);
            case TAKE_STACK -> take(context, Integer.MAX_VALUE);
            case COLLECT -> toggleCollect(context);
        }
    }

    private void cycleRowMode(MenuActionContext context) {
        Player player = context.player();
        MinionId minion = subject.apply(context.context());
        modes.next(player.getUniqueId());
        sweep.before(minion, () -> menus.open(player, MinionMenu.STORAGE, minion));
    }

    private void sortStorage(MenuActionContext context) {
        Player player = context.player();
        MinionId minion = subject.apply(context.context());
        StockOrder.byId(context.arg())
                .ifPresentOrElse(
                        order -> modes.orderBy(player.getUniqueId(), order),
                        () -> modes.nextOrder(player.getUniqueId()));
        sweep.before(minion, () -> menus.open(player, MinionMenu.STORAGE, minion));
    }

    private void take(MenuActionContext context, int wanted) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        StockItem row = context.context().entry(StockItem.class);
        Material material = Material.matchMaterial(row.material());
        if (material == null || wanted < 1) {
            return;
        }
        lane.offThread(
                player,
                () -> stockOf(id),
                stock -> stock.ifPresent(held -> {
                    int given = Math.min(Math.min(wanted, row.amount()), held.amountOf(row.material()));
                    if (given < 1) {
                        return;
                    }
                    int refused = handOver(player, material, given);
                    if (refused >= given) {
                        say(player, Keys.INVENTORY_FULL);
                        return;
                    }
                    lane.post(() -> stocks.save(id, held.remove(row.material(), given - refused)));
                    if (refused > 0) {
                        say(player, Keys.INVENTORY_FULL);
                    }
                }));
    }

    private static int handOver(Player player, Material material, int amount) {
        int refused = 0;
        for (ItemStack left :
                player.getInventory().addItem(new ItemStack(material, amount)).values()) {
            refused += left.getAmount();
        }
        return refused;
    }

    private void takeEverything(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        lane.offThread(
                player,
                () -> stockOf(id),
                stock -> stock.ifPresent(held -> {
                    Stock left = held;
                    boolean full = false;
                    for (StockItem item : held.items()) {
                        Material material = Material.matchMaterial(item.material());
                        if (material == null) {
                            continue;
                        }
                        int refused = handOver(player, material, item.amount());
                        left = left.remove(item.material(), item.amount() - refused);
                        full = full || refused > 0;
                    }
                    Stock emptied = left;
                    lane.post(() -> stocks.save(id, emptied));
                    if (full) {
                        say(player, Keys.INVENTORY_FULL);
                    }
                }));
    }

    private void toggleCollect(MenuActionContext context) {
        MinionId id = subject.apply(context.context());
        StockItem row = context.context().entry(StockItem.class);
        lane.post(() -> stocks.saveFilter(id, stocks.filterOf(id).toggled(row.material())));
    }

    private void refuel(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        FuelTier tier = context.context().entry(FuelTier.class);
        Material material = Material.matchMaterial(tier.item());
        if (material == null || !player.getInventory().contains(material)) {
            say(player, Keys.NO_FUEL_HELD);
            return;
        }
        lane.offThread(player, () -> minions.byId(id), found -> found.ifPresent(minion -> burn(player, minion, tier)));
    }

    private void burn(Player player, Minion minion, FuelTier tier) {
        Material material = Material.matchMaterial(tier.item());
        if (material == null || !HeldItems.takeOne(player.getInventory(), material)) {
            say(player, Keys.NO_FUEL_HELD);
            return;
        }
        Minion fuelled = minion.fuelled(fuel.get().charge(tier));
        lane.post(() -> minions.save(fuelled));
        view.refresh(fuelled);
        sweep.before(minion.id(), () -> menus.open(player, MinionMenu.FUEL, minion.id()));
        say(
                player,
                Keys.REFUELLED,
                Text.placeholder("actions", String.valueOf(fuelled.fuel().remainingActions())));
    }

    private void teleport(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        PluginSettings.Teleport rules = settings.current().teleport();
        if (!rules.enabled()) {
            say(player, Keys.TELEPORT_OFF);
            return;
        }
        long waiting = teleports.secondsLeft(player.getUniqueId(), rules.cooldownSeconds());
        if (waiting > 0) {
            say(player, Keys.TELEPORT_WAIT, Text.placeholder("seconds", String.valueOf(waiting)));
            return;
        }
        lane.offThread(
                player,
                () -> payFor(id, player.getUniqueId(), rules.cost()),
                trip -> travel(player, trip, rules.cost()));
    }

    private Trip payFor(MinionId id, UUID payer, double cost) {
        Optional<Minion> found = minions.byId(id);
        if (found.isEmpty()) {
            return new Trip.Nowhere();
        }
        Minion minion = found.get();
        World world = server.getWorld(minion.position().world());
        if (world == null) {
            return new Trip.Nowhere();
        }
        if (!payouts.charge(payer, cost)) {
            return new Trip.Poor();
        }
        teleports.used(payer);
        return new Trip.Ready(new Location(
                world,
                minion.position().x() + 0.5,
                minion.position().y() + 1.0,
                minion.position().z() + 0.5));
    }

    private void travel(Player player, Trip trip, double cost) {
        switch (trip) {
            case Trip.Nowhere ignored -> say(player, Keys.TELEPORT_OFF);
            case Trip.Poor ignored -> say(player, Keys.TELEPORT_POOR);
            case Trip.Ready ready -> {
                player.closeInventory();
                CompletableFuture<Void> answered = player.teleportAsync(ready.beside())
                        .thenAccept(moved -> {
                            if (Boolean.TRUE.equals(moved)) {
                                say(player, Keys.TELEPORTED, Text.placeholder("amount", Amounts.of(cost)));
                                return;
                            }
                            lane.post(() -> payouts.pay(player.getUniqueId(), cost));
                            say(player, Keys.TELEPORT_OFF);
                        });
                Objects.requireNonNull(answered, "answered");
            }
        }
    }

    private void collectBank(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        lane.offThread(player, () -> collectNow(id, player.getUniqueId()), got -> sayBank(player, got));
    }

    private Collected collectNow(MinionId id, UUID player) {
        Optional<Minion> found = minions.byId(id);
        if (found.isEmpty() || !found.get().owner().equals(player)) {
            return new Collected.NotYours();
        }
        if (bank.balanceOf(id) <= 0) {
            return new Collected.Empty();
        }
        double held = bank.withdraw(id);
        if (payouts.pay(player, held) != Payouts.Payment.PAID) {
            bank.deposit(id, held);
            return new Collected.Refused();
        }
        return new Collected.Paid(held);
    }

    private void sayBank(Player player, Collected got) {
        switch (got) {
            case Collected.Paid paid ->
                say(player, Keys.BANK_COLLECTED, Text.placeholder("amount", Amounts.of(paid.amount())));
            case Collected.Empty ignored -> say(player, Keys.BANK_EMPTY);
            case Collected.Refused ignored -> say(player, Keys.BANK_REFUSED);
            case Collected.NotYours ignored -> say(player, Keys.NOT_YOURS);
        }
    }

    private void replaceTool(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        if (!tools.enabled()) {
            say(player, Keys.TOOL_OFF);
            return;
        }
        lane.offThread(
                player,
                () -> wornOn(id),
                worn -> worn.ifPresentOrElse(found -> swapTool(player, found), () -> say(player, Keys.TOOL_NOT_WORN)));
    }

    private Optional<Worn> wornOn(MinionId id) {
        return minions.byId(id)
                .flatMap(minion -> levelOf(minion)
                        .map(level -> new Worn(minion, level, tools.usedBy(minion, level), tools.givenTo(minion))));
    }

    private void swapTool(Player player, Worn worn) {
        ItemStack inHand = player.getInventory().getItemInMainHand();
        if (inHand.getType().getMaxDurability() > 0) {
            ItemStack fresh = inHand.clone();
            fresh.setAmount(1);
            inHand.setAmount(inHand.getAmount() - 1);
            handOver(player, worn, fresh);
            return;
        }
        Material wanted = Material.matchMaterial(worn.level().heldItem());
        if (wanted == null || wanted.getMaxDurability() <= 0) {
            say(player, Keys.TOOL_NOT_WORN);
            return;
        }
        if (!HeldItems.takeOne(player.getInventory(), wanted)) {
            say(player, Keys.TOOL_NOT_HELD, Text.placeholder("tool", wanted.name()));
            return;
        }
        handOver(player, worn, new ItemStack(wanted, 1));
    }

    private void handOver(Player player, Worn worn, ItemStack fresh) {
        GivenTools.Given given = ToolItems.given(fresh);
        lane.post(() -> tools.give(worn.minion(), given));
        if (!tools.breaks() && worn.used() > 0) {
            giveBack(player, worn);
        }
        say(player, Keys.TOOL_REPLACED, Text.placeholder("tool", fresh.getType().name()));
    }

    private void giveBack(Player player, Worn worn) {
        ItemStack parked = ToolItems.item(worn.given().written())
                .orElseGet(() -> new ItemStack(
                        Material.matchMaterial(worn.level().heldItem()) == null
                                ? Material.STONE_PICKAXE
                                : Material.matchMaterial(worn.level().heldItem())));
        parked.setAmount(1);
        short max = parked.getType().getMaxDurability();
        if (max > 0 && parked.getItemMeta() instanceof Damageable damage) {
            damage.setDamage(Math.min(worn.used(), max - 1));
            parked.setItemMeta(damage);
        }
        player.getInventory().addItem(parked);
    }

    private void untrust(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        UUID other = context.context().entry(UUID.class);
        lane.offThread(
                player,
                () -> {
                    trust.untrust(id, other);
                    return other;
                },
                gone -> say(player, Keys.UNTRUSTED, Text.placeholder("player", nameOf(gone))));
    }

    private void buyMinion(MenuActionContext context) {
        MinionType type = context.context().entry(MinionType.class);
        Player player = context.player();
        if (!HandsOver.roomFor(player)) {
            say(player, Keys.NO_ROOM);
            return;
        }
        if (!purse.charge(player, context.arg())) {
            say(player, Keys.NOT_PAID);
            return;
        }
        player.getInventory().addItem(items.of(player, type, MinionId.fresh()));
        say(player, Keys.PLACED, Text.placeholder("type", type.id().value()));
    }

    private void adminRemove(MenuActionContext context) {
        Player player = context.player();
        MinionId id = subject.apply(context.context());
        lane.offThread(player, () -> removeNow(id, player.getUniqueId()), removed -> {
            if (!Boolean.TRUE.equals(removed)) {
                return;
            }
            view.forget(id);
            tools.forget(id);
            say(player, Keys.ADMIN_REMOVED, Text.placeholder("id", id.toString()));
        });
    }

    private Boolean removeNow(MinionId id, UUID operator) {
        if (minions.byId(id).isEmpty()) {
            return Boolean.FALSE;
        }
        minions.remove(id);
        audit.record(AuditTrail.Kind.BREAK, id, operator, "removed by an operator from the admin window");
        return Boolean.TRUE;
    }

    private Optional<Stock> stockOf(MinionId id) {
        return minions.byId(id).map(minion -> stocks.stockOf(id, capacityOf(minion)));
    }

    private Optional<MinionLevel> levelOf(Minion minion) {
        return types.get()
                .byId(minion.type())
                .map(type ->
                        type.levels().at(Math.min(minion.level(), type.levels().top())));
    }

    private int capacityOf(Minion minion) {
        return levelOf(minion).map(MinionLevel::storageSlots).orElse(1);
    }

    private String nameOf(UUID player) {
        Player online = server.getPlayer(player);
        return online == null ? player.toString() : online.getName();
    }

    private void say(Player player, Keys key, TagResolver... resolvers) {
        messages.send(player, key, resolvers);
        chimes.forKey(player, key);
    }
}
