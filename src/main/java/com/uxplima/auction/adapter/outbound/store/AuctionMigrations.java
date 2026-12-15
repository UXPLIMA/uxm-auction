package com.uxplima.auction.adapter.outbound.store;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmlib.storage.StorageException;
import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.storage.migration.MigrationRunner;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

final class AuctionMigrations {

    private AuctionMigrations() {}

    static void apply(Database database, Tables tables, List<Migration> migrations) {
        Objects.requireNonNull(database, "database");
        Objects.requireNonNull(tables, "tables");
        Objects.requireNonNull(migrations, "migrations");

        String history = historyTable(tables);
        MigrationRunner runner = new MigrationRunner(database, history);
        if (runner.currentVersion() == 0) {
            carryOver(database, tables, history);
        }
        runner.apply(migrations);
    }

    static String historyTable(Tables tables) {
        return tables.prefix() + "schema_history";
    }

    private static void record(Sql sql, String history, int version, String description) {
        sql.update("INSERT INTO " + history + " (version, description, applied_at_ms) VALUES (?, ?, ?)", bind -> {
            bind.setInt(1, version);
            bind.setString(2, description);
            bind.setLong(3, System.currentTimeMillis());
        });
    }

    private static int highestApplied(Sql sql, String history) {
        return sql
                .query(
                        "SELECT COALESCE(MAX(version), 0) AS highest FROM " + history,
                        bind -> {},
                        row -> row.getInt("highest"))
                .stream()
                .findFirst()
                .orElse(0);
    }

    private static void carryOver(Database database, Tables tables, String history) {
        if (!exists(database, tables.listing()) || !exists(database, MigrationRunner.DEFAULT_HISTORY_TABLE)) {
            return;
        }
        Sql sql = new Sql(database);
        int highest = highestApplied(sql, MigrationRunner.DEFAULT_HISTORY_TABLE);
        if (highest > 0) {
            record(sql, history, highest, "carried over from the record the library kept");
        }
    }

    private static boolean exists(Database database, String table) {
        try (Connection connection = database.connection()) {
            DatabaseMetaData about = connection.getMetaData();
            for (String name : List.of(table, table.toUpperCase(Locale.ROOT))) {
                try (ResultSet found = about.getTables(null, null, name, null)) {
                    if (found.next()) {
                        return true;
                    }
                }
            }
            return false;
        } catch (SQLException unreadable) {
            throw new StorageException("could not read the tables of the database", unreadable);
        }
    }
}
