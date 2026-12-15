package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.BidId;
import com.uxplima.auction.domain.BidState;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

final class BidRows {

    static final String COLUMNS = "id, listing_id, bidder, bidder_name, currency, amount, escrow_id, state, placed_at";

    private BidRows() {}

    static Bid read(ResultSet row) throws SQLException {
        return new Bid(
                new BidId(UUID.fromString(row.getString("id"))),
                ListingId.parse(row.getString("listing_id")),
                UUID.fromString(row.getString("bidder")),
                row.getString("bidder_name"),
                new Money(new CurrencyId(row.getString("currency")), new BigDecimal(row.getString("amount"))),
                new EscrowId(UUID.fromString(row.getString("escrow_id"))),
                BidState.valueOf(row.getString("state")),
                Instant.ofEpochMilli(row.getLong("placed_at")));
    }
}
