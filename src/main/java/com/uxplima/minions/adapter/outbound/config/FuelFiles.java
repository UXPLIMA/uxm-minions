package com.uxplima.minions.adapter.outbound.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.uxplima.minions.domain.fuel.FuelTier;
import com.uxplima.minions.domain.fuel.FuelTiers;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class FuelFiles {

    public record Loaded(FuelTiers tiers, List<String> problems) {

        public Loaded {
            Objects.requireNonNull(tiers, "tiers");
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
        }
    }

    private FuelFiles() {}

    public static Loaded load(Path file) {
        Objects.requireNonNull(file, "file");
        List<String> problems = new ArrayList<>();
        if (!Files.isRegularFile(file)) {
            problems.add("There is no " + file + ", so nothing burns as fuel on this server.");
            return new Loaded(FuelTiers.none(), problems);
        }
        List<FuelTier> tiers = new ArrayList<>();
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            root.node("tiers").childrenMap().forEach((key, node) -> {
                String id = String.valueOf(key);
                try {
                    tiers.add(new FuelTier(
                            id,
                            node.node("item").getString(""),
                            node.node("speed").getInt(0),
                            node.node("actions").getInt(0)));
                } catch (RuntimeException broken) {
                    problems.add("Cannot read the fuel tier " + id + ": " + broken.getMessage());
                }
            });
        } catch (ConfigurateException unreadable) {
            problems.add("Cannot read " + file + ": " + unreadable.getMessage());
            return new Loaded(FuelTiers.none(), problems);
        }
        tiers.sort(Comparator.comparingInt(FuelTier::speedPercent)
                .thenComparingInt(FuelTier::actions)
                .thenComparing(FuelTier::id));
        return new Loaded(new FuelTiers(tiers), problems);
    }
}
