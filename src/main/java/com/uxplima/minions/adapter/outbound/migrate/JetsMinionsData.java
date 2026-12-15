package com.uxplima.minions.adapter.outbound.migrate;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.uxmlib.common.Log;

public final class JetsMinionsData {

    private static final int FIELDS = 14;

    private static final String TABLE = "minion_data";

    private final Log log;

    public JetsMinionsData(Log log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public static List<String> notCarried() {
        return List.of(
                "the base64 blob at the end of every line, which only that plugin reads",
                "the health and hunger pair, which is its fuel model and not an action budget",
                "the actions counter, which counts its own actions under its own rules",
                "the stock, which it keeps in the linked chest or on the item and never in a row");
    }

    public List<ForeignMinion> read(Path source) {
        Objects.requireNonNull(source, "source");
        if (!Files.isRegularFile(source)) {
            return List.of();
        }
        return source.toString().endsWith(".yml") ? fromYaml(source) : fromSqlite(source);
    }

    private List<ForeignMinion> fromYaml(Path source) {
        YamlConfiguration file = YamlConfiguration.loadConfiguration(new File(source.toString()));
        ConfigurationSection players = file.getConfigurationSection("Players");
        if (players == null) {
            return List.of();
        }
        List<ForeignMinion> read = new ArrayList<>();
        for (String owner : players.getKeys(false)) {
            for (String line : players.getStringList("Players." + owner)) {
                lineOf(owner, line).ifPresent(read::add);
            }
        }
        return read;
    }

    private List<ForeignMinion> fromSqlite(Path source) {
        List<ForeignMinion> read = new ArrayList<>();
        String url = "jdbc:sqlite:" + source;
        try (Connection connection = DriverManager.getConnection(url);
                PreparedStatement statement = connection.prepareStatement("SELECT * FROM " + TABLE);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                rowOf(rows).ifPresent(read::add);
            }
        } catch (SQLException unreadable) {
            log.error("could not read " + source + " as a JetsMinions database", unreadable);
        }
        return read;
    }

    private Optional<ForeignMinion> lineOf(String owner, String line) {
        String[] parts = line.split(",", -1);
        if (parts.length < FIELDS) {
            log.warn("skipping a JetsMinions line with {} fields", parts.length);
            return Optional.empty();
        }
        try {
            return Optional.of(new ForeignMinion(
                    UUID.fromString(owner.trim()),
                    parts[0].trim(),
                    new BlockPosition(parts[1].trim(), number(parts[2]), number(parts[3]), number(parts[4])),
                    ForeignMinion.facingOfYaw(Double.parseDouble(parts[5].trim())),
                    Math.max(1, number(parts[12])),
                    Optional.empty(),
                    chestOf(parts[7], parts[8], parts[9], parts[10])));
        } catch (IllegalArgumentException notTheirs) {
            log.warn("skipping a JetsMinions line this reader could not make sense of: {}", line);
            return Optional.empty();
        }
    }

    private Optional<ForeignMinion> rowOf(ResultSet row) throws SQLException {
        try {
            return Optional.of(new ForeignMinion(
                    UUID.fromString(row.getString("uuid").trim()),
                    row.getString("miniontype").trim(),
                    new BlockPosition(
                            row.getString("world"), row.getInt("xpos"), row.getInt("ypos"), row.getInt("zpos")),
                    ForeignMinion.facingOfYaw(row.getInt("yaw")),
                    Math.max(1, row.getInt("level")),
                    Optional.empty(),
                    chestOf(
                            row.getString("worldChest"),
                            String.valueOf(row.getInt("chestx")),
                            String.valueOf(row.getInt("chesty")),
                            String.valueOf(row.getInt("chestz")))));
        } catch (IllegalArgumentException notTheirs) {
            log.warn("skipping a JetsMinions row this reader could not make sense of");
            return Optional.empty();
        }
    }

    private static Optional<BlockPosition> chestOf(String world, String x, String y, String z) {
        String named = world == null ? "" : world.trim();
        if (named.isEmpty() || "null".equalsIgnoreCase(named) || "none".equalsIgnoreCase(named)) {
            return Optional.empty();
        }
        return Optional.of(new BlockPosition(named, number(x), number(y), number(z)));
    }

    private static int number(String field) {
        return (int) Math.floor(Double.parseDouble(field.trim()));
    }
}
