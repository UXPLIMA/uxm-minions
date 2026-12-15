package com.uxplima.minions.adapter.outbound.store;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.minions.application.port.AuditTrail;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlAuditTrail implements AuditTrail {

    private final Database database;

    private final String table;

    public SqlAuditTrail(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.table = Objects.requireNonNull(tables, "tables").audit();
    }

    public int prune(java.time.Duration retention) {
        Objects.requireNonNull(retention, "retention");
        if (retention.isZero() || retention.isNegative()) {
            return 0;
        }
        return pruneBefore(System.currentTimeMillis() - retention.toMillis());
    }

    public int pruneBefore(long millis) {
        return database.transaction(sql ->
                sql.update("DELETE FROM " + table + " WHERE at_millis < ?", statement -> statement.setLong(1, millis)));
    }

    @Override
    public void record(Kind kind, MinionId minion, UUID actor, String detail) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(detail, "detail");
        database.inTransaction(sql -> sql.update(
                "INSERT INTO " + table + " (minion_id, actor, kind, detail, at_millis) VALUES (?, ?, ?, ?, ?)",
                statement -> {
                    statement.setString(1, minion.toString());
                    statement.setString(2, actor.toString());
                    statement.setString(3, kind.name());
                    statement.setString(4, detail.length() > 255 ? detail.substring(0, 255) : detail);
                    statement.setLong(5, System.currentTimeMillis());
                }));
    }

    public List<String> historyOf(MinionId minion, int limit) {
        Objects.requireNonNull(minion, "minion");
        int rows = Math.max(1, Math.min(limit, 100));
        return database.transaction(sql -> sql.query(
                "SELECT kind, detail FROM " + table + " WHERE minion_id = ? ORDER BY at_millis DESC LIMIT ?",
                statement -> {
                    statement.setString(1, minion.toString());
                    statement.setInt(2, rows);
                },
                row -> row.getString("kind") + " " + row.getString("detail")));
    }
}
