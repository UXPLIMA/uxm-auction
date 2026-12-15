package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.auction.application.port.PriceHistory;
import com.uxplima.auction.domain.ItemFingerprint;
import com.uxplima.auction.domain.PricePoint;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlPriceHistory implements PriceHistory {

    private final Sql sql;
    private final Tables tables;

    public SqlPriceHistory(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public void sold(PricePoint point) {
        Objects.requireNonNull(point, "point");
        String statement = "INSERT INTO " + tables.pricePoint()
                + " (id, item_hash, material, currency, total, units, happened_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        sql.update(statement, bind -> {
            bind.setString(1, UUID.randomUUID().toString());
            bind.setString(2, point.item().value());
            bind.setString(3, point.material());
            bind.setString(4, point.total().currency().value());
            bind.setString(5, point.total().amount().toPlainString());
            bind.setLong(6, point.units());
            bind.setLong(7, point.happenedAt().toEpochMilli());
        });
    }

    @Override
    public List<PricePoint> of(ItemFingerprint item, int limit) {
        Objects.requireNonNull(item, "item");
        if (limit < 1) {
            return List.of();
        }
        String query = "SELECT item_hash, material, currency, total, units, happened_at FROM " + tables.pricePoint()
                + " WHERE item_hash = ? ORDER BY happened_at DESC, id DESC LIMIT ?";
        return sql.query(
                query,
                bind -> {
                    bind.setString(1, item.value());
                    bind.setInt(2, limit);
                },
                row -> new PricePoint(
                        new ItemFingerprint(row.getString("item_hash")),
                        row.getString("material"),
                        new Money(new CurrencyId(row.getString("currency")), new BigDecimal(row.getString("total"))),
                        row.getInt("units"),
                        Instant.ofEpochMilli(row.getLong("happened_at"))));
    }

    @Override
    public int forget(Instant before) {
        Objects.requireNonNull(before, "before");
        return sql.update(
                "DELETE FROM " + tables.pricePoint() + " WHERE happened_at <= ?",
                bind -> bind.setLong(1, before.toEpochMilli()));
    }
}
