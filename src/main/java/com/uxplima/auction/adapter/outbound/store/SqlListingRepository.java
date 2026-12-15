package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlListingRepository implements ListingRepository {

    private final Sql sql;
    private final Tables tables;

    public SqlListingRepository(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public void insert(Listing listing, byte[] itemData) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(itemData, "itemData");
        String statement = "INSERT INTO " + tables.listing()
                + " (id, kind, seller_uuid, seller_name, material, hash_enchanted, hash_exact, plain_name,"
                + " plain_lore, category, currency, unit_price, unit_price_sort, amount, remaining, retail,"
                + " state, created_at, expires_at, item_data)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        sql.update(statement, bind -> {
            bind.setString(1, listing.id().toString());
            bind.setString(2, listing.kind().name());
            bind.setString(3, ListingRows.sellerUuid(listing.seller()));
            bind.setString(4, listing.seller().displayName());
            bind.setString(5, listing.item().material());
            bind.setString(6, listing.item().identity().enchanted().value());
            bind.setString(7, listing.item().identity().exact().value());
            bind.setString(8, listing.item().plainName());
            bind.setString(9, listing.item().plainLore());
            bind.setString(10, listing.item().category().value());
            bind.setString(11, listing.unitPrice().currency().value());
            bind.setString(12, listing.unitPrice().amount().toPlainString());
            bind.setDouble(13, listing.unitPrice().amount().doubleValue());
            bind.setInt(14, listing.amount());
            bind.setInt(15, listing.remaining());
            bind.setInt(16, listing.retail() ? 1 : 0);
            bind.setString(17, listing.state().name());
            bind.setLong(18, listing.createdAt().toEpochMilli());
            bind.setLong(19, listing.expiresAt().toEpochMilli());
            bind.setBytes(20, itemData);
        });
    }

    @Override
    public Optional<Listing> byId(ListingId id) {
        Objects.requireNonNull(id, "id");
        String query = "SELECT " + ListingRows.COLUMNS + " FROM " + tables.listing() + " WHERE id = ?";
        return sql.queryFirst(query, bind -> bind.setString(1, id.toString()), ListingRows::read);
    }

    @Override
    public Optional<byte[]> itemDataOf(ListingId id) {
        Objects.requireNonNull(id, "id");
        String query = "SELECT item_data FROM " + tables.listing() + " WHERE id = ?";
        return sql.queryFirst(query, bind -> bind.setString(1, id.toString()), row -> row.getBytes("item_data"));
    }

    @Override
    public Map<ListingId, byte[]> itemDataOf(Collection<ListingId> ids) {
        Objects.requireNonNull(ids, "ids");
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<ListingId> asked = List.copyOf(ids);
        StringBuilder marks = new StringBuilder();
        for (int at = 0; at < asked.size(); at++) {
            marks.append(at == 0 ? "?" : ", ?");
        }
        String query = "SELECT id, item_data FROM " + tables.listing() + " WHERE id IN (" + marks + ")";
        Map<ListingId, byte[]> found = new LinkedHashMap<>();
        List<Map.Entry<ListingId, byte[]>> rows = sql.query(
                query,
                bind -> {
                    for (int at = 0; at < asked.size(); at++) {
                        bind.setString(at + 1, asked.get(at).toString());
                    }
                },
                row -> Map.entry(ListingId.parse(row.getString("id")), row.getBytes("item_data")));
        for (Map.Entry<ListingId, byte[]> row : rows) {
            found.put(row.getKey(), row.getValue());
        }
        return found;
    }

    @Override
    public List<Listing> activeOf(UUID seller) {
        Objects.requireNonNull(seller, "seller");
        String query = "SELECT " + ListingRows.COLUMNS + " FROM " + tables.listing()
                + " WHERE state = ? AND seller_uuid = ? ORDER BY created_at DESC";
        return sql.query(
                query,
                bind -> {
                    bind.setString(1, ListingState.ACTIVE.name());
                    bind.setString(2, seller.toString());
                },
                ListingRows::read);
    }

    @Override
    public boolean repriceTo(ListingId id, Money unitPrice) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(unitPrice, "unitPrice");
        int moved = sql.update(
                "UPDATE " + tables.listing() + " SET unit_price = ?, unit_price_sort = ?"
                        + " WHERE id = ? AND state = ? AND currency = ?",
                bind -> {
                    bind.setString(1, unitPrice.amount().toPlainString());
                    bind.setDouble(2, unitPrice.amount().doubleValue());
                    bind.setString(3, id.toString());
                    bind.setString(4, ListingState.ACTIVE.name());
                    bind.setString(5, unitPrice.currency().value());
                });
        return moved == 1;
    }

    @Override
    public boolean extendTo(ListingId id, Instant until) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(until, "until");
        int moved = sql.update(
                "UPDATE " + tables.listing() + " SET expires_at = ?" + " WHERE id = ? AND state = ? AND expires_at < ?",
                bind -> {
                    bind.setLong(1, until.toEpochMilli());
                    bind.setString(2, id.toString());
                    bind.setString(3, ListingState.ACTIVE.name());
                    bind.setLong(4, until.toEpochMilli());
                });
        return moved == 1;
    }

    @Override
    public int countActiveOf(UUID seller) {
        Objects.requireNonNull(seller, "seller");
        String query = "SELECT COUNT(*) AS total FROM " + tables.listing() + " WHERE state = ? AND seller_uuid = ?";
        return sql.queryFirst(
                        query,
                        bind -> {
                            bind.setString(1, ListingState.ACTIVE.name());
                            bind.setString(2, seller.toString());
                        },
                        row -> row.getInt("total"))
                .orElse(0);
    }
}
