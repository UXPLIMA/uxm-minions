package com.uxplima.minions.adapter.outbound.render;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.minions.application.catalogue.MinionTypes;
import com.uxplima.minions.application.port.MinionView;
import com.uxplima.minions.domain.ArmourColour;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.skin.Skin;
import com.uxplima.minions.domain.skin.Skins;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.SkullData;
import com.uxplima.uxmlib.packet.npc.ArmorStandPart;
import com.uxplima.uxmlib.packet.npc.EquipmentSlot;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class PacketMinionView implements MinionView {

    private static final String ARMOUR_STAND = "armor_stand";

    private static final double STAND_OFFSET = 0.0;

    private static final float SWING_PITCH = -60.0f;

    private static final float REST_PITCH = -10.0f;

    private static final java.time.Duration SWING_LENGTH = java.time.Duration.ofMillis(250);

    private final Server server;

    private final Scheduler scheduler;

    private final NpcPackets packets;

    private final Supplier<MinionTypes> types;

    private final Supplier<Skins> skins;

    private final Supplier<Boolean> animation;

    private final Map<MinionId, Drawn> drawn = new ConcurrentHashMap<>();

    public PacketMinionView(
            Server server,
            Scheduler scheduler,
            NpcPackets packets,
            Supplier<MinionTypes> types,
            Supplier<Skins> skins,
            Supplier<Boolean> animation) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.types = Objects.requireNonNull(types, "types");
        this.skins = Objects.requireNonNull(skins, "skins");
        this.animation = Objects.requireNonNull(animation, "animation");
    }

    @Override
    public void show(Minion minion, UUID viewer) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(viewer, "viewer");
        Player player = server.getPlayer(viewer);
        if (player == null) {
            return;
        }
        Drawn body = drawn.computeIfAbsent(minion.id(), id -> new Drawn(packets.allocateEntityId(), UUID.randomUUID()));
        body.viewers.add(viewer);
        send(player, spawnBundle(minion, body));
    }

    @Override
    public void hide(MinionId minion, UUID viewer) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(viewer, "viewer");
        Drawn body = drawn.get(minion);
        if (body == null || !body.viewers.remove(viewer)) {
            return;
        }
        Player player = server.getPlayer(viewer);
        if (player != null) {
            send(player, packets.remove(body.entityId));
        }
    }

    @Override
    public void refresh(Minion minion) {
        Objects.requireNonNull(minion, "minion");
        Drawn body = drawn.get(minion.id());
        if (body == null) {
            return;
        }
        for (UUID viewer : new LinkedHashSet<>(body.viewers)) {
            Player player = server.getPlayer(viewer);
            if (player == null) {
                body.viewers.remove(viewer);
                continue;
            }
            send(player, spawnBundle(minion, body));
        }
    }

    @Override
    public void animate(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        if (!animation.get()) {
            return;
        }
        Drawn body = drawn.get(minion);
        if (body == null) {
            return;
        }
        Object raised = packets.armorStandPose(body.entityId, ArmorStandPart.RIGHT_ARM, SWING_PITCH, 0f, 0f);
        Object rest = packets.armorStandPose(body.entityId, ArmorStandPart.RIGHT_ARM, REST_PITCH, 0f, 0f);
        for (UUID viewer : new LinkedHashSet<>(body.viewers)) {
            Player player = server.getPlayer(viewer);
            if (player == null) {
                continue;
            }
            send(player, raised);
            scheduler.entityLater(player, SWING_LENGTH, () -> packets.send(player, rest));
        }
    }

    @Override
    public void forget(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        Drawn body = drawn.remove(minion);
        if (body == null) {
            return;
        }
        Object remove = packets.remove(body.entityId);
        for (UUID viewer : body.viewers) {
            Player player = server.getPlayer(viewer);
            if (player != null) {
                send(player, remove);
            }
        }
    }

    public void forgetViewer(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        for (Drawn body : drawn.values()) {
            body.viewers.remove(viewer);
        }
    }

    public Optional<MinionId> minionOf(int entityId) {
        for (Map.Entry<MinionId, Drawn> entry : drawn.entrySet()) {
            if (entry.getValue().entityId == entityId) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    public boolean isShownTo(MinionId minion, UUID viewer) {
        Drawn body = drawn.get(minion);
        return body != null && body.viewers.contains(viewer);
    }

    private Object spawnBundle(Minion minion, Drawn body) {
        BlockPosition where = minion.position();
        List<Object> bundle = new ArrayList<>();
        bundle.add(packets.spawnEntity(
                body.entityId,
                body.uuid,
                ARMOUR_STAND,
                where.x() + 0.5,
                where.y() + STAND_OFFSET,
                where.z() + 0.5,
                minion.facing().yaw(),
                0.0f));
        bundle.add(packets.armorStandFlags(body.entityId, true, true, true, false));
        bundle.add(packets.bodyLook(
                body.entityId, minion.facing().yaw(), minion.facing().yaw()));
        bundle.add(packets.equipment(body.entityId, equipmentOf(minion)));
        return packets.bundle(bundle);
    }

    private Map<EquipmentSlot, ItemStack> equipmentOf(Minion minion) {
        Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
        Optional<MinionType> type = types.get().byId(minion.type());
        Optional<MinionLevel> level = type.map(found ->
                found.levels().at(Math.min(minion.level(), found.levels().top())));
        Optional<Skin> skin = skins.get().byId(minion.skin());

        ArmourColour body = skin.map(Skin::body)
                .orElseGet(() -> level.map(MinionLevel::armour).orElse(new ArmourColour(255, 255, 255)));
        ArmourColour legs = skin.map(Skin::legs).orElse(body);
        ArmourColour boots = skin.map(Skin::boots).orElse(body);

        worn.put(EquipmentSlot.HEAD, head(minion, skin));
        worn.put(EquipmentSlot.CHEST, dyed(Material.LEATHER_CHESTPLATE, body));
        worn.put(EquipmentSlot.LEGS, dyed(Material.LEATHER_LEGGINGS, legs));
        worn.put(EquipmentSlot.FEET, dyed(Material.LEATHER_BOOTS, boots));

        String held = skin.map(Skin::heldItem)
                .filter(item -> !item.isBlank())
                .orElseGet(() -> level.map(MinionLevel::heldItem).orElse(""));
        materialOf(held).ifPresent(tool -> worn.put(EquipmentSlot.MAINHAND, new ItemStack(tool)));
        return worn;
    }

    private ItemStack head(Minion minion, Optional<Skin> skin) {
        String source = skin.map(Skin::headSource).orElse(Skin.OWNER_HEAD);
        SkullData data =
                Skin.OWNER_HEAD.equalsIgnoreCase(source) ? SkullData.ofUuid(minion.owner()) : SkullData.parse(source);
        return ItemBuilder.of(Material.PLAYER_HEAD).skull(data).build();
    }

    private static ItemStack dyed(Material material, ArmourColour colour) {
        return ItemBuilder.of(material)
                .leatherColor(Color.fromRGB(colour.red(), colour.green(), colour.blue()))
                .build();
    }

    private void send(Player viewer, Object packet) {
        scheduler.entity(viewer, () -> packets.send(viewer, packet));
    }

    private static Optional<Material> materialOf(String name) {
        return name.isBlank() ? Optional.empty() : Optional.ofNullable(Material.matchMaterial(name));
    }

    private static final class Drawn {

        private final int entityId;

        private final UUID uuid;

        private final Set<UUID> viewers = ConcurrentHashMap.newKeySet();

        private Drawn(int entityId, UUID uuid) {
            this.entityId = entityId;
            this.uuid = uuid;
        }
    }
}
