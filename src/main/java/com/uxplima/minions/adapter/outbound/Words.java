package com.uxplima.minions.adapter.outbound;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.skin.Skin;
import com.uxplima.uxmlib.item.VanillaNames;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class Words {

    private final Messages messages;

    public Words(Messages messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public String of(Player viewer, String line) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(line, "line");
        if (!line.startsWith("@")) {
            return line;
        }
        String path = line.substring(1);
        return PlainTextComponentSerializer.plainText().serialize(messages.render(viewer, MessageKey.of(path, path)));
    }

    public String of(
            Player viewer, String line, net.kyori.adventure.text.minimessage.tag.resolver.TagResolver... values) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(line, "line");
        if (!line.startsWith("@")) {
            return line;
        }
        String path = line.substring(1);
        return PlainTextComponentSerializer.plainText()
                .serialize(messages.render(viewer, MessageKey.of(path, path), values));
    }

    public String coloured(Player viewer, String line) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(line, "line");
        if (!line.startsWith("@")) {
            return line;
        }
        String path = line.substring(1);
        return MiniMessage.miniMessage().serialize(messages.render(viewer, MessageKey.of(path, path)));
    }

    public String vanilla(Player viewer, String material) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(material, "material");
        Material known = Material.matchMaterial(material);
        return known == null ? material : VanillaNames.mini(known, messages.catalog(), messages.localeOf(viewer));
    }

    public String nameOf(Player viewer, MinionType type) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(type, "type");
        return type.displayName(messages.localeOf(viewer), Locale.ENGLISH);
    }

    public String nameOf(Player viewer, Skin skin) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(skin, "skin");
        return skin.displayName(messages.localeOf(viewer), Locale.ENGLISH);
    }

    public Locale localeOf(Player viewer) {
        return messages.localeOf(viewer);
    }
}
