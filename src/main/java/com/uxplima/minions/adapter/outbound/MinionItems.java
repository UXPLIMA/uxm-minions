package com.uxplima.minions.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.MinionTypeId;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Pdc;

public final class MinionItems {

    public static final String ID_KEY = "minion-id";

    public static final String TYPE_KEY = "minion-type";

    private final NamespacedKey idKey;

    private final NamespacedKey typeKey;

    private final Words words;

    public MinionItems(NamespacedKey idKey, NamespacedKey typeKey, Words words) {
        this.idKey = Objects.requireNonNull(idKey, "idKey");
        this.typeKey = Objects.requireNonNull(typeKey, "typeKey");
        this.words = Objects.requireNonNull(words, "words");
    }

    public ItemStack of(Player owner, MinionType type, MinionId id) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
        Material icon = Optional.ofNullable(Material.matchMaterial(type.icon())).orElse(Material.ARMOR_STAND);
        return ItemBuilder.of(icon)
                .name(net.kyori.adventure.text.Component.text(words.nameOf(owner, type)))
                .editPersistentData(data -> {
                    Pdc.set(data, idKey, PersistentDataType.STRING, id.toString());
                    Pdc.set(data, typeKey, PersistentDataType.STRING, type.id().value());
                })
                .build();
    }

    public Optional<MinionId> idOf(ItemStack item) {
        Objects.requireNonNull(item, "item");
        return Pdc.read(item)
                .get(idKey, PersistentDataType.STRING)
                .map(MinionItems::parseId)
                .flatMap(id -> id);
    }

    public Optional<MinionTypeId> typeOf(ItemStack item) {
        Objects.requireNonNull(item, "item");
        return Pdc.read(item).get(typeKey, PersistentDataType.STRING).flatMap(MinionItems::parseType);
    }

    public boolean isMinion(ItemStack item) {
        return typeOf(item).isPresent();
    }

    private static Optional<MinionId> parseId(String written) {
        try {
            return Optional.of(MinionId.parse(written));
        } catch (IllegalArgumentException notAnIdentity) {
            return Optional.empty();
        }
    }

    private static Optional<MinionTypeId> parseType(String written) {
        try {
            return Optional.of(new MinionTypeId(written.toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException notAType) {
            return Optional.empty();
        }
    }
}
