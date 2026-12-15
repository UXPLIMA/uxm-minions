package com.uxplima.minions.adapter.outbound.store;

import java.util.List;
import java.util.Objects;

import com.uxplima.minions.application.port.Bank;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlBank implements Bank {

    private final Database database;

    private final String table;

    private final String upsert;

    public SqlBank(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.table = Objects.requireNonNull(tables, "tables").bank();
        this.upsert = database.dialect().upsert(table, "minion_id", List.of("minion_id", "amount"));
    }

    @Override
    public double balanceOf(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return database.transaction(sql -> sql.queryFirst(
                        "SELECT amount FROM " + table + " WHERE minion_id = ?",
                        statement -> statement.setString(1, minion.toString()),
                        row -> row.getDouble("amount")))
                .orElse(0.0);
    }

    @Override
    public void deposit(MinionId minion, double amount) {
        Objects.requireNonNull(minion, "minion");
        if (amount <= 0) {
            return;
        }
        database.inTransaction(sql -> {
            double held = sql.queryFirst(
                            "SELECT amount FROM " + table + " WHERE minion_id = ?",
                            statement -> statement.setString(1, minion.toString()),
                            row -> row.getDouble("amount"))
                    .orElse(0.0);
            sql.update(upsert, statement -> {
                statement.setString(1, minion.toString());
                statement.setDouble(2, held + amount);
            });
        });
    }

    @Override
    public double withdraw(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return database.transaction(sql -> {
            double held = sql.queryFirst(
                            "SELECT amount FROM " + table + " WHERE minion_id = ?",
                            statement -> statement.setString(1, minion.toString()),
                            row -> row.getDouble("amount"))
                    .orElse(0.0);
            sql.update(
                    "DELETE FROM " + table + " WHERE minion_id = ?",
                    statement -> statement.setString(1, minion.toString()));
            return held;
        });
    }
}
