package com.uxplima.auction.adapter.outbound.store;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.Watchlist;
import com.uxplima.auction.domain.ItemFingerprint;
import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.Watch;
import com.uxplima.auction.domain.WatchId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlWatchlist implements Watchlist {

    private static final String COLUMNS =
            "id, owner, owner_name, material, hash_enchanted, hash_exact, strictness, item_name, created_at";

    private final Sql sql;
    private final Tables tables;

    public SqlWatchlist(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Watch add(
            UUID owner,
            String ownerName,
            ItemIdentity wanted,
            MatchStrictness strictness,
            String itemName,
            Instant now) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(wanted, "wanted");
        Objects.requireNonNull(strictness, "strictness");
        Objects.requireNonNull(itemName, "itemName");
        Objects.requireNonNull(now, "now");

        Watch watch = new Watch(WatchId.random(), owner, ownerName, wanted, strictness, itemName, now);
        String statement = "INSERT INTO " + tables.watch() + " (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try {
            sql.update(statement, bind -> {
                bind.setString(1, watch.id().toString());
                bind.setString(2, owner.toString());
                bind.setString(3, ownerName);
                bind.setString(4, wanted.material());
                bind.setString(5, wanted.enchanted().value());
                bind.setString(6, wanted.exact().value());
                bind.setString(7, strictness.name());
                bind.setString(8, itemName);
                bind.setLong(9, now.toEpochMilli());
            });
            return watch;
        } catch (RuntimeException clash) {
            return find(owner, wanted, strictness).orElseThrow(() -> clash);
        }
    }

    @Override
    public Optional<Watch> byId(WatchId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                "SELECT " + COLUMNS + " FROM " + tables.watch() + " WHERE id = ?",
                bind -> bind.setString(1, id.toString()),
                SqlWatchlist::read);
    }

    @Override
    public boolean forget(WatchId id, UUID owner) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        return sql.update("DELETE FROM " + tables.watch() + " WHERE id = ? AND owner = ?", bind -> {
                    bind.setString(1, id.toString());
                    bind.setString(2, owner.toString());
                })
                > 0;
    }

    @Override
    public List<Watch> of(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + tables.watch() + " WHERE owner = ? ORDER BY created_at DESC, id DESC",
                bind -> bind.setString(1, owner.toString()),
                SqlWatchlist::read);
    }

    @Override
    public int countOf(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return sql.queryFirst(
                        "SELECT COUNT(*) AS held FROM " + tables.watch() + " WHERE owner = ?",
                        bind -> bind.setString(1, owner.toString()),
                        row -> row.getInt("held"))
                .orElse(0);
    }

    @Override
    public List<Watch> waitingFor(ItemIdentity listed, int limit) {
        Objects.requireNonNull(listed, "listed");
        if (limit < 1) {
            return List.of();
        }
        List<Watch> found = new ArrayList<>();
        for (MatchStrictness level : MatchStrictness.values()) {
            if (found.size() >= limit) {
                break;
            }
            found.addAll(waitingAt(level, listed, limit - found.size()));
        }
        return List.copyOf(found);
    }

    @Override
    public Optional<Watch> find(UUID owner, ItemIdentity wanted, MatchStrictness strictness) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(wanted, "wanted");
        Objects.requireNonNull(strictness, "strictness");
        String query = "SELECT " + COLUMNS + " FROM " + tables.watch()
                + " WHERE owner = ? AND strictness = ? AND material = ? AND hash_exact = ?";
        return sql.queryFirst(
                query,
                bind -> {
                    bind.setString(1, owner.toString());
                    bind.setString(2, strictness.name());
                    bind.setString(3, wanted.material());
                    bind.setString(4, wanted.exact().value());
                },
                SqlWatchlist::read);
    }

    private List<Watch> waitingAt(MatchStrictness level, ItemIdentity listed, int limit) {
        String column =
                switch (level) {
                    case MATERIAL -> "material";
                    case ENCHANTED -> "hash_enchanted";
                    case EXACT -> "hash_exact";
                };
        String query = "SELECT " + COLUMNS + " FROM " + tables.watch() + " WHERE strictness = ? AND " + column
                + " = ? ORDER BY created_at ASC, id ASC LIMIT ?";
        return sql.query(
                query,
                bind -> {
                    bind.setString(1, level.name());
                    bind.setString(2, listed.columnValue(level));
                    bind.setInt(3, limit);
                },
                SqlWatchlist::read);
    }

    private static Watch read(ResultSet row) throws SQLException {
        return new Watch(
                WatchId.parse(row.getString("id")),
                UUID.fromString(row.getString("owner")),
                row.getString("owner_name"),
                new ItemIdentity(
                        row.getString("material"),
                        new ItemFingerprint(row.getString("hash_enchanted")),
                        new ItemFingerprint(row.getString("hash_exact"))),
                MatchStrictness.valueOf(row.getString("strictness")),
                row.getString("item_name"),
                Instant.ofEpochMilli(row.getLong("created_at")));
    }
}
