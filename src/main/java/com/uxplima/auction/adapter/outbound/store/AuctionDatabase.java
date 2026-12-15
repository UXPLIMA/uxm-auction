package com.uxplima.auction.adapter.outbound.store;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Dialect;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class AuctionDatabase implements AutoCloseable {

    private final Database database;
    private final Tables tables;
    private final StorageSettings storage;

    private AuctionDatabase(Database database, Tables tables, StorageSettings storage) {
        this.database = database;
        this.tables = tables;
        this.storage = storage;
    }

    public static AuctionDatabase open(StorageSettings storage, Path dataFolder) {
        Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Database database = storage.open(dataFolder, "uxmAuction");
        Tables tables = Tables.of(storage);
        Consumer<Database> migrate = into -> AuctionMigrations.apply(into, tables, migrations(into, tables));
        StorageCopy.atStart(storage, dataFolder, migrate, database);
        return new AuctionDatabase(database, tables, storage);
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

    private static List<Migration> migrations(Database database, Tables tables) {
        Dialect dialect = database.dialect();
        return AuctionSchema.migrations(dialect, tables);
    }
}
