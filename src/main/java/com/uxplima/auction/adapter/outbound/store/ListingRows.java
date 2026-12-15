package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

import com.uxplima.auction.domain.CategoryId;
import com.uxplima.auction.domain.ItemFingerprint;
import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import org.jspecify.annotations.Nullable;

final class ListingRows {

    static final String COLUMNS = "id, kind, seller_uuid, seller_name, material, hash_enchanted, hash_exact, "
            + "plain_name, plain_lore, category, currency, unit_price, amount, remaining, retail, state, "
            + "created_at, expires_at";

    private ListingRows() {}

    static Listing read(ResultSet row) throws SQLException {
        CurrencyId currency = new CurrencyId(row.getString("currency"));
        ItemIdentity identity = new ItemIdentity(
                row.getString("material"),
                new ItemFingerprint(row.getString("hash_enchanted")),
                new ItemFingerprint(row.getString("hash_exact")));
        ListedItem item = new ListedItem(
                identity,
                row.getString("plain_name"),
                row.getString("plain_lore"),
                new CategoryId(row.getString("category")));
        return new Listing(
                ListingId.parse(row.getString("id")),
                ListingKind.valueOf(row.getString("kind")),
                seller(row.getString("seller_uuid"), row.getString("seller_name")),
                item,
                new Money(currency, new BigDecimal(row.getString("unit_price"))),
                row.getInt("amount"),
                row.getInt("remaining"),
                row.getInt("retail") != 0,
                ListingState.valueOf(row.getString("state")),
                Instant.ofEpochMilli(row.getLong("created_at")),
                Instant.ofEpochMilli(row.getLong("expires_at")));
    }

    private static Seller seller(@Nullable String uuid, String name) {
        return uuid == null ? new Seller.Server(name) : new Seller.Player(UUID.fromString(uuid), name);
    }

    static @Nullable String sellerUuid(Seller seller) {
        return seller instanceof Seller.Player player ? player.id().toString() : null;
    }
}
