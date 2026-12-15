package com.uxplima.minions.adapter.outbound.store;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.minions.application.port.TrustList;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlTrustList implements TrustList {

    private final Database database;

    private final String table;

    public SqlTrustList(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.table = Objects.requireNonNull(tables, "tables").trust();
    }

    @Override
    public List<UUID> trustedOn(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return database.transaction(sql -> sql.query(
                "SELECT player_id FROM " + table + " WHERE minion_id = ?",
                statement -> statement.setString(1, minion.toString()),
                row -> UUID.fromString(row.getString("player_id"))));
    }

    @Override
    public boolean isTrusted(MinionId minion, UUID player) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> sql.queryFirst(
                        "SELECT 1 FROM " + table + " WHERE minion_id = ? AND player_id = ?",
                        statement -> {
                            statement.setString(1, minion.toString());
                            statement.setString(2, player.toString());
                        },
                        row -> Boolean.TRUE))
                .orElse(Boolean.FALSE);
    }

    @Override
    public void trust(MinionId minion, UUID player) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(player, "player");
        if (isTrusted(minion, player)) {
            return;
        }
        database.inTransaction(sql ->
                sql.update("INSERT INTO " + table + " (minion_id, player_id) VALUES (?, ?)", statement -> {
                    statement.setString(1, minion.toString());
                    statement.setString(2, player.toString());
                }));
    }

    @Override
    public void untrust(MinionId minion, UUID player) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(player, "player");
        database.inTransaction(sql ->
                sql.update("DELETE FROM " + table + " WHERE minion_id = ? AND player_id = ?", statement -> {
                    statement.setString(1, minion.toString());
                    statement.setString(2, player.toString());
                }));
    }
}
