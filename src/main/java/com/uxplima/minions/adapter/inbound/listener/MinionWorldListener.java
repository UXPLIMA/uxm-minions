package com.uxplima.minions.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import com.uxplima.minions.adapter.inbound.gui.ClickLane;
import com.uxplima.minions.adapter.outbound.MinionItems;
import com.uxplima.minions.adapter.outbound.job.MinionKills;
import com.uxplima.minions.adapter.outbound.job.SpawnerJob;
import com.uxplima.minions.adapter.outbound.job.SpawnerOrigins;
import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.message.Keys;
import com.uxplima.minions.application.place.PlaceMinion;
import com.uxplima.minions.application.port.MinionRepository;
import com.uxplima.minions.application.port.MinionView;
import com.uxplima.minions.application.port.OutputSink;
import com.uxplima.minions.application.port.Permissions;
import com.uxplima.minions.application.port.WorkQueue;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Facing;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.minions.domain.economy.MobOrigin;
import com.uxplima.minions.domain.limit.LimitDecision;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class MinionWorldListener implements Listener {

    private sealed interface Settled {

        record Decided(PlaceMinion.Result result) implements Settled {}

        record Unrecorded() implements Settled {}
    }

    private final PlaceMinion placer;

    private final MinionRepository minions;

    private final Supplier<MinionTypes> types;

    private final MinionItems items;

    private final MinionView view;

    private final Messages messages;

    private final Permissions permissions;

    private final SpawnerJob spawners;

    private final SpawnerOrigins origins;

    private final MinionKills kills;

    private final OutputSink output;

    private final WorkQueue queue;

    private final ClickLane lane;

    private final StandingBlocks standing;

    private final Log log;

    private final Supplier<String> bypassPermission;

    public MinionWorldListener(
            PlaceMinion placer,
            MinionRepository minions,
            Supplier<MinionTypes> types,
            MinionItems items,
            MinionView view,
            Messages messages,
            Permissions permissions,
            SpawnerJob spawners,
            SpawnerOrigins origins,
            MinionKills kills,
            OutputSink output,
            WorkQueue queue,
            ClickLane lane,
            StandingBlocks standing,
            Log log,
            Supplier<String> bypassPermission) {
        this.placer = Objects.requireNonNull(placer, "placer");
        this.minions = Objects.requireNonNull(minions, "minions");
        this.types = Objects.requireNonNull(types, "types");
        this.items = Objects.requireNonNull(items, "items");
        this.view = Objects.requireNonNull(view, "view");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.spawners = Objects.requireNonNull(spawners, "spawners");
        this.origins = Objects.requireNonNull(origins, "origins");
        this.kills = Objects.requireNonNull(kills, "kills");
        this.output = Objects.requireNonNull(output, "output");
        this.queue = Objects.requireNonNull(queue, "queue");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.standing = Objects.requireNonNull(standing, "standing");
        this.log = Objects.requireNonNull(log, "log");
        this.bypassPermission = Objects.requireNonNull(bypassPermission, "bypassPermission");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ItemStack held = event.getItemInHand();
        if (items.typeOf(held).isEmpty()) {
            return;
        }
        event.setCancelled(true);
        place(event.getPlayer(), held, event.getHand(), event.getBlockPlaced());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        ItemStack held = event.getItem();
        Block clicked = event.getClickedBlock();
        if (held == null
                || clicked == null
                || held.getType().isBlock()
                || items.typeOf(held).isEmpty()) {
            return;
        }
        event.setCancelled(true);
        Block target = clicked.getRelative(event.getBlockFace());
        if (!target.isReplaceable()) {
            return;
        }
        place(event.getPlayer(), held, EquipmentSlot.HAND, target);
    }

    private void place(Player player, ItemStack held, EquipmentSlot hand, Block block) {
        Optional<MinionTypeId> typeId = items.typeOf(held);
        if (typeId.isEmpty()) {
            return;
        }
        PlaceMinion.Request request = new PlaceMinion.Request(
                items.idOf(held).orElseGet(MinionId::fresh),
                player.getUniqueId(),
                typeId.get(),
                new BlockPosition(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()),
                facingOf(player),
                "default",
                permissions.has(player.getUniqueId(), bypassPermission.get()));
        ItemStack one = oneOf(held);
        hold(player, hand, rest(held));
        lane.offThread(player, () -> settle(request), settled -> answer(player, one, hand, request, settled));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        BlockPosition where = new BlockPosition(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        if (!standing.holds(where)) {
            return;
        }
        event.setCancelled(true);
        messages.send(event.getPlayer(), Keys.OCCUPIED);
        queue.async(() -> {
            if (minions.at(where).isEmpty()) {
                standing.forget(where);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawnerSpawn(SpawnerSpawnEvent event) {
        Block block = event.getSpawner() == null ? null : event.getSpawner().getBlock();
        if (block == null) {
            return;
        }
        boolean driven = spawners.driverOf(block.getWorld().getName(), block.getX(), block.getY(), block.getZ())
                .isPresent();
        origins.record(event.getEntity().getUniqueId(), driven ? MobOrigin.SPAWNER_MINION : MobOrigin.SPAWNER);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity mob = event.getEntity();
        origins.forget(mob.getUniqueId());
        Optional<MinionKills.Mark> mark = kills.take(mob.getUniqueId());
        if (mark.isEmpty()) {
            return;
        }
        List<StockItem> drops = new ArrayList<>();
        for (ItemStack stack : event.getDrops()) {
            drops.add(new StockItem(stack.getType().name(), stack.getAmount()));
        }
        event.getDrops().clear();
        if (!mark.get().pays() || drops.isEmpty()) {
            return;
        }
        deliver(mark.get().minion(), drops);
    }

    private void deliver(MinionId id, List<StockItem> drops) {
        queue.async(() -> minions.byId(id)
                .ifPresent(minion -> types.get().byId(minion.type()).ifPresent(type -> {
                    int level = Math.min(minion.level(), type.levels().top());
                    output.deliver(minion, type.levels().at(level), drops);
                })));
    }

    private Settled settle(PlaceMinion.Request request) {
        try {
            return new Settled.Decided(placer.place(request));
        } catch (RuntimeException unwritable) {
            log.error("A minion could not be placed, so the item goes back to its owner.", unwritable);
            return new Settled.Unrecorded();
        }
    }

    private void answer(
            Player player, ItemStack one, EquipmentSlot hand, PlaceMinion.Request request, Settled settled) {
        switch (settled) {
            case Settled.Decided decided -> answer(player, one, hand, request.type(), decided.result());
            case Settled.Unrecorded ignored -> {
                giveBack(player, one, hand);
                messages.send(player, Keys.PLACE_UNRECORDED);
            }
        }
    }

    private void answer(
            Player player, ItemStack one, EquipmentSlot hand, MinionTypeId type, PlaceMinion.Result result) {
        if (result instanceof PlaceMinion.Result.Placed placed) {
            standing.add(placed.minion().position());
            view.show(placed.minion(), player.getUniqueId());
            messages.send(player, Keys.PLACED, Text.placeholder("type", type.value()));
            return;
        }
        giveBack(player, one, hand);
        refuse(player, result);
    }

    private void refuse(Player player, PlaceMinion.Result result) {
        switch (result) {
            case PlaceMinion.Result.NotYourLand ignored -> messages.send(player, Keys.NOT_YOUR_LAND);
            case PlaceMinion.Result.Occupied ignored -> messages.send(player, Keys.OCCUPIED);
            case PlaceMinion.Result.BlockTaken taken -> messages.send(player, Keys.BLOCK_TAKEN);
            case PlaceMinion.Result.DuplicateIdentity ignored -> messages.send(player, Keys.DUPLICATE);
            case PlaceMinion.Result.UnknownType unknown ->
                messages.send(
                        player,
                        Keys.UNKNOWN_TYPE,
                        Text.placeholder("type", unknown.type().value()));
            case PlaceMinion.Result.OverLimit over -> refuse(player, over.decision());
            case PlaceMinion.Result.Placed ignored -> {}
        }
    }

    private void refuse(Player player, LimitDecision decision) {
        switch (decision) {
            case LimitDecision.OverTotal total ->
                messages.send(
                        player,
                        Keys.OVER_TOTAL,
                        Text.placeholder("placed", String.valueOf(total.placed())),
                        Text.placeholder("limit", String.valueOf(total.limit())));
            case LimitDecision.OverType type ->
                messages.send(
                        player,
                        Keys.OVER_TYPE,
                        Text.placeholder("type", type.type().value()),
                        Text.placeholder("placed", String.valueOf(type.placed())),
                        Text.placeholder("limit", String.valueOf(type.limit())));
            case LimitDecision.OverChunkDensity chunk ->
                messages.send(player, Keys.OVER_CHUNK, Text.placeholder("limit", String.valueOf(chunk.limit())));
            case LimitDecision.WorldNotAllowed world ->
                messages.send(player, Keys.WORLD_REFUSED, Text.placeholder("world", world.world()));
            case LimitDecision.Allowed ignored -> {}
        }
    }

    private void giveBack(Player player, ItemStack one, EquipmentSlot hand) {
        ItemStack holding = held(player, hand);
        if (holding.getType() == Material.AIR) {
            hold(player, hand, one);
            return;
        }
        if (holding.isSimilar(one) && holding.getAmount() < holding.getMaxStackSize()) {
            holding.setAmount(holding.getAmount() + 1);
            hold(player, hand, holding);
            return;
        }
        if (!player.getInventory().addItem(one).isEmpty()) {
            log.warn(
                    "{} filled their inventory while a minion was being placed, so the item has nowhere to go.",
                    player.getName());
        }
    }

    private static ItemStack held(Player player, EquipmentSlot hand) {
        PlayerInventory carried = player.getInventory();
        return hand == EquipmentSlot.OFF_HAND ? carried.getItemInOffHand() : carried.getItemInMainHand();
    }

    private static void hold(Player player, EquipmentSlot hand, ItemStack stack) {
        PlayerInventory carried = player.getInventory();
        if (hand == EquipmentSlot.OFF_HAND) {
            carried.setItemInOffHand(stack);
        } else {
            carried.setItemInMainHand(stack);
        }
    }

    private static ItemStack oneOf(ItemStack held) {
        ItemStack one = held.clone();
        one.setAmount(1);
        return one;
    }

    private static ItemStack rest(ItemStack held) {
        ItemStack left = held.clone();
        left.setAmount(held.getAmount() - 1);
        return left.getAmount() <= 0 ? new ItemStack(Material.AIR) : left;
    }

    private static Facing facingOf(Player player) {
        Location standing = player.getLocation();
        return Facing.parse(named(standing == null ? 0.0f : standing.getYaw()));
    }

    private static String named(float yaw) {
        float turned = (yaw % 360 + 360) % 360;
        if (turned < 45 || turned >= 315) {
            return "south";
        }
        if (turned < 135) {
            return "west";
        }
        if (turned < 225) {
            return "north";
        }
        return "east";
    }
}
