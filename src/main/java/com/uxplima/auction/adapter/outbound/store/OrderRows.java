package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.ItemFingerprint;
import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

final class OrderRows {

    static final String COLUMNS = "id, buyer, buyer_name, material, hash_enchanted, hash_exact, strictness, "
            + "currency, unit_price, amount, remaining, auto_fill, state, created_at, expires_at";

    private OrderRows() {}

    static BuyOrder read(ResultSet row) throws SQLException {
        ItemIdentity wanted = new ItemIdentity(
                row.getString("material"),
                new ItemFingerprint(row.getString("hash_enchanted")),
                new ItemFingerprint(row.getString("hash_exact")));
        return new BuyOrder(
                new OrderId(UUID.fromString(row.getString("id"))),
                UUID.fromString(row.getString("buyer")),
                row.getString("buyer_name"),
                wanted,
                MatchStrictness.valueOf(row.getString("strictness")),
                new Money(new CurrencyId(row.getString("currency")), new BigDecimal(row.getString("unit_price"))),
                row.getInt("amount"),
                row.getInt("remaining"),
                row.getInt("auto_fill") != 0,
                OrderState.valueOf(row.getString("state")),
                Instant.ofEpochMilli(row.getLong("created_at")),
                Instant.ofEpochMilli(row.getLong("expires_at")));
    }
}
