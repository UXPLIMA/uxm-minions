package com.uxplima.minions.adapter.outbound.store;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.minions.application.port.Ledger;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlLedger implements Ledger {

    private static final String PRODUCED = "PRODUCED";

    private static final String PAID = "PAID";

    public record Earnings(String type, double money) {

        public Earnings {
            Objects.requireNonNull(type, "type");
        }

        public boolean isPlaced() {
            return !type.isBlank();
        }
    }

    private final Database database;

    private final String table;

    private final String minions;

    private final boolean enabled;

    public SqlLedger(Database database, Tables tables, boolean enabled) {
        this.database = Objects.requireNonNull(database, "database");
        Objects.requireNonNull(tables, "tables");
        this.table = tables.ledger();
        this.minions = tables.minion();
        this.enabled = enabled;
    }

    @Override
    public void produced(MinionId minion, UUID owner, String material, int amount) {
        write(minion, owner, PRODUCED, material, amount, 0.0);
    }

    @Override
    public void paid(MinionId minion, UUID owner, double amount) {
        write(minion, owner, PAID, "", 0, amount);
    }

    public double totalPaidTo(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return database.transaction(sql -> sql.queryFirst(
                        "SELECT COALESCE(SUM(money), 0) FROM " + table + " WHERE owner = ? AND kind = ?",
                        statement -> {
                            statement.setString(1, owner.toString());
                            statement.setString(2, PAID);
                        },
                        row -> row.getDouble(1)))
                .orElse(0.0);
    }

    public double totalPaidBy(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        return database.transaction(sql -> sql.queryFirst(
                        "SELECT COALESCE(SUM(money), 0) FROM " + table + " WHERE minion_id = ? AND kind = ?",
                        statement -> {
                            statement.setString(1, minion.toString());
                            statement.setString(2, PAID);
                        },
                        row -> row.getDouble(1)))
                .orElse(0.0);
    }

    public List<Earnings> paidPerType(UUID owner, int limit) {
        Objects.requireNonNull(owner, "owner");
        return database.transaction(sql -> sql.query(
                "SELECT COALESCE(m.type, '') AS type, SUM(l.money) AS money FROM " + table + " l"
                        + " LEFT JOIN " + minions + " m ON m.id = l.minion_id"
                        + " WHERE l.owner = ? AND l.kind = ?"
                        + " GROUP BY COALESCE(m.type, '') ORDER BY money DESC LIMIT "
                        + Math.max(1, Math.min(limit, 100)),
                statement -> {
                    statement.setString(1, owner.toString());
                    statement.setString(2, PAID);
                },
                row -> new Earnings(row.getString("type"), row.getDouble("money"))));
    }

    public int prune(Duration retention) {
        Objects.requireNonNull(retention, "retention");
        if (retention.isZero() || retention.isNegative()) {
            return 0;
        }
        long cutoff = System.currentTimeMillis() - retention.toMillis();
        return database.transaction(sql ->
                sql.update("DELETE FROM " + table + " WHERE at_millis < ?", statement -> statement.setLong(1, cutoff)));
    }

    private void write(MinionId minion, UUID owner, String kind, String material, int amount, double money) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(owner, "owner");
        if (!enabled) {
            return;
        }
        database.inTransaction(sql -> sql.update(
                "INSERT INTO " + table + " (minion_id, owner, kind, material, amount, money, at_millis)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?)",
                statement -> {
                    statement.setString(1, minion.toString());
                    statement.setString(2, owner.toString());
                    statement.setString(3, kind);
                    statement.setString(4, material);
                    statement.setInt(5, amount);
                    statement.setDouble(6, money);
                    statement.setLong(7, System.currentTimeMillis());
                }));
    }
}
