package com.uxplima.minions.adapter.outbound.store;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.minions.application.port.StockRepository;
import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.stock.CollectFilter;
import com.uxplima.minions.domain.stock.Stock;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlStockRepository implements StockRepository {

    private final Database database;

    private final String stock;

    private final String filter;

    public SqlStockRepository(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        Objects.requireNonNull(tables, "tables");
        this.stock = tables.stock();
        this.filter = tables.filter();
    }

    @Override
    public Stock stockOf(MinionId minion, int capacitySlots) {
        Objects.requireNonNull(minion, "minion");
        List<StockItem> items = database.transaction(sql -> sql.query(
                "SELECT material, amount FROM " + stock + " WHERE minion_id = ? ORDER BY material",
                statement -> statement.setString(1, minion.toString()),
                row -> new StockItem(row.getString("material"), row.getInt("amount"))));
        return new Stock(items, capacitySlots, Stock.DEFAULT_STACK_SIZE);
    }

    @Override
    public void save(MinionId minion, Stock contents) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(contents, "contents");
        database.inTransaction(sql -> {
            sql.update(
                    "DELETE FROM " + stock + " WHERE minion_id = ?",
                    statement -> statement.setString(1, minion.toString()));
            for (StockItem item : contents.items()) {
                sql.update("INSERT INTO " + stock + " (minion_id, material, amount) VALUES (?, ?, ?)", statement -> {
                    statement.setString(1, minion.toString());
                    statement.setString(2, item.material());
                    statement.setInt(3, item.amount());
                });
            }
        });
    }

    @Override
    public Map<MinionId, Integer> usedSlots() {
        List<Held> rows = database.transaction(sql -> sql.query(
                "SELECT minion_id, amount FROM " + stock,
                statement -> {},
                row -> new Held(row.getString("minion_id"), row.getInt("amount"))));
        Map<MinionId, Integer> used = new HashMap<>();
        for (Held row : rows) {
            int slots = (row.amount() + Stock.DEFAULT_STACK_SIZE - 1) / Stock.DEFAULT_STACK_SIZE;
            used.merge(MinionId.parse(row.minion()), slots, Integer::sum);
        }
        return Map.copyOf(used);
    }

    private record Held(String minion, int amount) {}

    @Override
    public CollectFilter filterOf(MinionId minion) {
        Objects.requireNonNull(minion, "minion");
        Set<String> refused = new LinkedHashSet<>(database.transaction(sql -> sql.query(
                "SELECT material FROM " + filter + " WHERE minion_id = ?",
                statement -> statement.setString(1, minion.toString()),
                row -> row.getString("material"))));
        return new CollectFilter(refused);
    }

    @Override
    public void saveFilter(MinionId minion, CollectFilter contents) {
        Objects.requireNonNull(minion, "minion");
        Objects.requireNonNull(contents, "contents");
        database.inTransaction(sql -> {
            sql.update(
                    "DELETE FROM " + filter + " WHERE minion_id = ?",
                    statement -> statement.setString(1, minion.toString()));
            for (String material : contents.refused()) {
                sql.update("INSERT INTO " + filter + " (minion_id, material) VALUES (?, ?)", statement -> {
                    statement.setString(1, minion.toString());
                    statement.setString(2, material);
                });
            }
        });
    }
}
