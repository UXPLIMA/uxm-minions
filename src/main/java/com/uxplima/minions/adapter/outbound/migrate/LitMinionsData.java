package com.uxplima.minions.adapter.outbound.migrate;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Facing;
import com.uxplima.uxmlib.common.Log;

public final class LitMinionsData {

    private static final String TABLE = "Minion";

    private static final Set<String> REQUIRED = Set.of("owner", "world", "x", "y", "z");

    private final Log log;

    public LitMinionsData(Log log) {
        this.log = Objects.requireNonNull(log, "log");
    }

    public static List<String> notCarried() {
        return List.of(
                "the stock, which they hold as their own serialisation of an item",
                "the hunger, which is their fuel model and not an action budget",
                "the experience and the actions counter, which are their own progress rules",
                "the skin, the particles and the hologram switches, which name their files and not ours",
                "the trusted list, whose table name their mapping layer decides and changes");
    }

    public List<ForeignMinion> read(String jdbcUrl) {
        Objects.requireNonNull(jdbcUrl, "jdbcUrl");
        List<ForeignMinion> read = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(jdbcUrl);
                PreparedStatement statement = connection.prepareStatement("SELECT * FROM " + TABLE);
                ResultSet rows = statement.executeQuery()) {
            Set<String> columns = columnsOf(rows.getMetaData());
            if (!columns.containsAll(REQUIRED)) {
                log.warn("the table {} does not carry the columns a LitMinions minion has", TABLE);
                return List.of();
            }
            while (rows.next()) {
                rowOf(rows, columns).ifPresent(read::add);
            }
        } catch (SQLException unreadable) {
            log.error("could not read " + jdbcUrl + " as a LitMinions database", unreadable);
        }
        return read;
    }

    private static Set<String> columnsOf(ResultSetMetaData meta) throws SQLException {
        Set<String> columns = new LinkedHashSet<>();
        for (int at = 1; at <= meta.getColumnCount(); at++) {
            columns.add(meta.getColumnLabel(at).toLowerCase(Locale.ROOT));
        }
        return columns;
    }

    private Optional<ForeignMinion> rowOf(ResultSet row, Set<String> columns) throws SQLException {
        String owner = row.getString("owner");
        String world = row.getString("world");
        if (owner == null || world == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new ForeignMinion(
                    UUID.fromString(owner.trim()),
                    typeOf(row, columns),
                    new BlockPosition(world, row.getInt("x"), row.getInt("y"), row.getInt("z")),
                    facingOf(text(row, columns, "minionface")),
                    Math.max(1, columns.contains("level") ? row.getInt("level") : 1),
                    Optional.ofNullable(text(row, columns, "name")).filter(named -> !named.isBlank()),
                    Optional.empty()));
        } catch (IllegalArgumentException notTheirs) {
            log.warn("skipping a LitMinions row this reader could not make sense of");
            return Optional.empty();
        }
    }

    private static String typeOf(ResultSet row, Set<String> columns) throws SQLException {
        for (String candidate : List.of("dtype", "minion_type", "type")) {
            String named = text(row, columns, candidate);
            if (named != null && !named.isBlank()) {
                return named;
            }
        }
        return "miner";
    }

    private static @org.jspecify.annotations.Nullable String text(ResultSet row, Set<String> columns, String column)
            throws SQLException {
        return columns.contains(column) ? row.getString(column) : null;
    }

    private static Facing facingOf(@org.jspecify.annotations.Nullable String face) {
        if (face == null) {
            return Facing.NORTH;
        }
        try {
            return Facing.parse(face);
        } catch (IllegalArgumentException notOne) {
            return Facing.NORTH;
        }
    }
}
