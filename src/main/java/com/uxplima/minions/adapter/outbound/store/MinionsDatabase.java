package com.uxplima.minions.adapter.outbound.store;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class MinionsDatabase implements AutoCloseable {

    private final Database database;

    private final Tables tables;

    private final StorageSettings storage;

    private MinionsDatabase(Database database, Tables tables, StorageSettings storage) {
        this.database = database;
        this.tables = tables;
        this.storage = storage;
    }

    public static MinionsDatabase open(StorageSettings storage, Path dataFolder, List<Migration> migrations) {
        Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(migrations, "migrations");
        Database database = storage.open(dataFolder, "uxmMinions");
        Consumer<Database> migrate = into -> storage.migrate(into, migrations, "minion");
        StorageCopy.atStart(storage, dataFolder, migrate, database);
        return new MinionsDatabase(database, Tables.of(storage), storage);
    }

    public String describe() {
        return storage.describe(database);
    }

    public Database database() {
        return database;
    }

    public Tables tables() {
        return tables;
    }

    @Override
    public void close() {
        database.close();
    }
}
