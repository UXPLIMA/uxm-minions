package com.uxplima.minions.adapter.outbound.store;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.minions.application.port.SlotGrants;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlSlotGrants implements SlotGrants {

    private final Database database;

    private final String table;

    private final String upsert;

    public SqlSlotGrants(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.table = Objects.requireNonNull(tables, "tables").grant();
        this.upsert = database.dialect().upsert(table, "player_id", List.of("player_id", "slots"));
    }

    @Override
    public int grantedTo(UUID player) {
        Objects.requireNonNull(player, "player");
        return database.transaction(sql -> sql.queryFirst(
                        "SELECT slots FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, player.toString()),
                        row -> row.getInt("slots")))
                .orElse(0);
    }

    @Override
    public void grant(UUID player, int slots) {
        Objects.requireNonNull(player, "player");
        if (slots < 0) {
            throw new IllegalArgumentException("a slot grant is never negative, got: " + slots);
        }
        database.inTransaction(sql -> sql.update(upsert, statement -> {
            statement.setString(1, player.toString());
            statement.setInt(2, slots);
        }));
    }
}
