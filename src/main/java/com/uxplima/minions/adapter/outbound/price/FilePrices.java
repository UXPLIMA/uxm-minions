package com.uxplima.minions.adapter.outbound.price;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.application.port.Prices;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class FilePrices implements Prices {

    public static final String ID = "file";

    private final Map<String, Double> table;

    private FilePrices(Map<String, Double> table) {
        this.table = Map.copyOf(table);
    }

    public static FilePrices load(Path file) {
        Objects.requireNonNull(file, "file");
        Map<String, Double> table = new HashMap<>();
        if (!Files.isRegularFile(file)) {
            return new FilePrices(table);
        }
        try {
            ConfigurationNode root =
                    HoconConfigurationLoader.builder().path(file).build().load();
            root.node("prices").childrenMap().forEach((material, value) -> {
                double price = value.getDouble(0.0);
                if (price > 0) {
                    table.put(String.valueOf(material).toUpperCase(Locale.ROOT), price);
                }
            });
        } catch (ConfigurateException unreadable) {
            throw new IllegalStateException("Cannot read " + file + ": " + unreadable.getMessage(), unreadable);
        }
        return new FilePrices(table);
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean available() {
        return !table.isEmpty();
    }

    @Override
    public Optional<Double> unitPrice(String material) {
        Objects.requireNonNull(material, "material");
        return Optional.ofNullable(table.get(material.toUpperCase(Locale.ROOT)));
    }

    public int size() {
        return table.size();
    }
}
