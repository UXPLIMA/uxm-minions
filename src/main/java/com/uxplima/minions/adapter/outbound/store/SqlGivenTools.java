package com.uxplima.minions.adapter.outbound.store;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.adapter.outbound.tool.ToolItems;
import com.uxplima.minions.application.port.GivenTools;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlGivenTools implements GivenTools {

    private final Database database;

    private final String table;

    private final String upsert;

    public SqlGivenTools(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.table = Objects.requireNonNull(tables, "tables").given();
        this.upsert = database.dialect().upsert(table, "minion_id", List.of("minion_id", "item"));
    }

    @Override
    public Optional<Given> of(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return database.transaction(sql -> sql.queryFirst(
                "SELECT item FROM " + table + " WHERE minion_id = ?",
                statement -> statement.setString(1, minion.toString()),
                row -> ToolItems.read(row.getString("item"))));
    }

    @Override
    public void give(MinionId minion, Given tool) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(tool, "tool");
        if (!tool.isPresent()) {
            take(minion);
            return;
        }
        database.inTransaction(sql -> sql.update(upsert, statement -> {
            statement.setString(1, minion.toString());
            statement.setString(2, tool.written());
        }));
    }

    @Override
    public void take(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        database.inTransaction(sql -> sql.update(
                "DELETE FROM " + table + " WHERE minion_id = ?",
                statement -> statement.setString(1, minion.toString())));
    }
}
