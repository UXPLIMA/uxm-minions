package com.uxplima.minions.adapter.outbound.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import com.uxplima.minions.domain.ArmourColour;
import com.uxplima.minions.domain.skin.Skin;
import com.uxplima.minions.domain.skin.Skins;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class SkinFiles {

    public record Loaded(Skins skins, List<String> problems) {

        public Loaded {
            Objects.requireNonNull(skins, "skins");
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }
    }

    private SkinFiles() {}

    public static Loaded load(Path file) {
        Objects.requireNonNull(file, "file");
        List<String> problems = new ArrayList<>();
        if (!Files.isRegularFile(file)) {
            return new Loaded(Skins.none(), problems);
        }
        Map<String, Skin> skins = new TreeMap<>();
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            root.node("skins").childrenMap().forEach((key, node) -> {
                String id = String.valueOf(key);
                try {
                    skins.put(id, readSkin(id, node));
                } catch (RuntimeException broken) {
                    problems.add("Cannot read the skin " + id + ": " + broken.getMessage());
                }
            });
        } catch (ConfigurateException unreadable) {
            problems.add("Cannot read " + file + ": " + unreadable.getMessage());
            return new Loaded(Skins.none(), problems);
        }
        return new Loaded(new Skins(skins), problems);
    }

    private static Skin readSkin(String id, ConfigurationNode node) {
        Map<Locale, String> names = ContentLines.names(node.node("name"), SkinFiles::localeOf);
        return new Skin(
                id,
                names,
                node.node("head").getString(Skin.OWNER_HEAD),
                colour(node.node("body")),
                colour(node.node("legs")),
                colour(node.node("boots")),
                node.node("held-item").getString(""),
                node.node("permission").getString(""));
    }

    private static ArmourColour colour(ConfigurationNode node) {
        return new ArmourColour(
                node.node("red").getInt(0),
                node.node("green").getInt(0),
                node.node("blue").getInt(0));
    }

    private static Locale localeOf(String tag) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        if (locale.getLanguage().isEmpty()) {
            throw new IllegalArgumentException("not a language tag: " + tag);
        }
        return locale;
    }
}
