package com.uxplima.minions.adapter.outbound.store;

import java.util.List;
import java.util.Objects;

import com.uxplima.minions.application.port.ToolWear;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlToolWear implements ToolWear {

    private final Database database;

    private final String table;

    private final String upsert;

    public SqlToolWear(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.table = Objects.requireNonNull(tables, "tables").tool();
        this.upsert = database.dialect().upsert(table, "minion_id", List.of("minion_id", "used"));
    }

    @Override
    public int usedBy(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return database.transaction(sql -> sql.queryFirst(
                        "SELECT used FROM " + table + " WHERE minion_id = ?",
                        statement -> statement.setString(1, minion.toString()),
                        row -> row.getInt("used")))
                .orElse(0);
    }

    @Override
    public void wear(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        database.inTransaction(sql -> {
            int used = sql.queryFirst(
                            "SELECT used FROM " + table + " WHERE minion_id = ?",
                            statement -> statement.setString(1, minion.toString()),
                            row -> row.getInt("used"))
                    .orElse(0);
            sql.update(upsert, statement -> {
                statement.setString(1, minion.toString());
                statement.setInt(2, used + 1);
            });
        });
    }

    @Override
    public void reset(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        database.inTransaction(sql -> sql.update(
                "DELETE FROM " + table + " WHERE minion_id = ?",
                statement -> statement.setString(1, minion.toString())));
    }
}
