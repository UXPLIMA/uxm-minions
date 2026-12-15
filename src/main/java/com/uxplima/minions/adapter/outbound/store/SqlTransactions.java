package com.uxplima.minions.adapter.outbound.store;

import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.minions.application.port.Transactions;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlTransactions implements Transactions {

    private final Database database;

    public SqlTransactions(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public <R> R inOne(Supplier<R> work) {
        Objects.requireNonNull(work, "work");
        return database.transaction(sql -> work.get());
    }
}
