package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.HouseFacts;
import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.BidState;
import com.uxplima.auction.domain.CategoryId;
import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.EscrowState;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxState;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import org.jspecify.annotations.Nullable;

public final class SqlHouseFacts implements HouseFacts {

    private static final String CLAIMED = "CLAIMED";

    private final Sql sql;
    private final Tables tables;

    public SqlHouseFacts(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Numbers numbers() {
        return new Numbers(
                count(
                        "SELECT COUNT(*) AS found FROM " + tables.listing() + " WHERE state = ?",
                        ListingState.ACTIVE.name()),
                count(
                        "SELECT COUNT(*) AS found FROM " + tables.listing() + " WHERE state = ? AND kind = ?",
                        ListingState.ACTIVE.name(),
                        ListingKind.BIDDING.name()),
                count("SELECT COUNT(*) AS found FROM " + tables.order() + " WHERE state = ?", OrderState.OPEN.name()),
                count(
                        "SELECT COUNT(*) AS found FROM " + tables.mailbox() + " WHERE state = ?",
                        MailboxState.WAITING.name()),
                count("SELECT COUNT(*) AS found FROM " + tables.escrow() + " WHERE state = ?", EscrowState.HELD.name()),
                count("SELECT COUNT(*) AS found FROM " + tables.sale() + " WHERE state = ?", CLAIMED));
    }

    @Override
    public Mine mine(UUID player) {
        Objects.requireNonNull(player, "player");
        String who = player.toString();
        return new Mine(
                count(
                        "SELECT COUNT(*) AS found FROM " + tables.listing() + " WHERE state = ? AND seller_uuid = ?",
                        ListingState.ACTIVE.name(),
                        who),
                count(
                        "SELECT COUNT(*) AS found FROM " + tables.bid() + " WHERE bidder = ? AND state = ?",
                        who,
                        BidState.LEADING.name()),
                count(
                        "SELECT COUNT(*) AS found FROM " + tables.order() + " WHERE buyer = ? AND state = ?",
                        who,
                        OrderState.OPEN.name()),
                count(
                        "SELECT COUNT(*) AS found FROM " + tables.mailbox() + " WHERE owner = ? AND state = ?",
                        who,
                        MailboxState.WAITING.name()));
    }

    @Override
    public int inCategory(CategoryId category) {
        Objects.requireNonNull(category, "category");
        return count(
                "SELECT COUNT(*) AS found FROM " + tables.listing() + " WHERE state = ? AND category = ?",
                ListingState.ACTIVE.name(),
                category.value());
    }

    @Override
    public Optional<Money> topPrice(String material) {
        Objects.requireNonNull(material, "material");
        String query = "SELECT currency, unit_price FROM " + tables.listing()
                + " WHERE state = ? AND material = ? ORDER BY unit_price_sort DESC, id DESC LIMIT 1";
        return sql.queryFirst(
                query,
                bind -> {
                    bind.setString(1, ListingState.ACTIVE.name());
                    bind.setString(2, material);
                },
                row -> new Money(
                        new CurrencyId(row.getString("currency")), new BigDecimal(row.getString("unit_price"))));
    }

    @Override
    public Optional<About> about(ListingId id) {
        Objects.requireNonNull(id, "id");
        String query =
                "SELECT " + ListingRows.COLUMNS + ", closed_at, closed_by FROM " + tables.listing() + " WHERE id = ?";
        return sql.queryFirst(query, bind -> bind.setString(1, id.toString()), row -> row(row))
                .map(found -> new About(found.listing(), found.closedBy(), found.closedAt(), bids(id), held(id)));
    }

    private List<Bid> bids(ListingId listing) {
        String query =
                "SELECT " + BidRows.COLUMNS + " FROM " + tables.bid() + " WHERE listing_id = ? ORDER BY placed_at DESC";
        return sql.query(query, bind -> bind.setString(1, listing.toString()), BidRows::read);
    }

    private List<Escrow> held(ListingId listing) {
        String query = "SELECT " + EscrowRows.COLUMNS + " FROM " + tables.escrow()
                + " WHERE reference = ? AND state = ? ORDER BY held_at";
        return sql.query(
                query,
                bind -> {
                    bind.setString(1, listing.toString());
                    bind.setString(2, EscrowState.HELD.name());
                },
                EscrowRows::read);
    }

    private int count(String query, String... values) {
        return sql.queryFirst(
                        query,
                        bind -> {
                            for (int at = 0; at < values.length; at++) {
                                bind.setString(at + 1, values[at]);
                            }
                        },
                        row -> row.getInt("found"))
                .orElse(0);
    }

    private static Closed row(ResultSet row) throws SQLException {
        Listing listing = ListingRows.read(row);
        String closedBy = row.getString("closed_by");
        long closedAt = row.getLong("closed_at");
        boolean stillOpen = row.wasNull();
        return new Closed(listing, closedBy, stillOpen ? null : Instant.ofEpochMilli(closedAt));
    }

    private record Closed(
            Listing listing,
            @Nullable String closedBy,
            @Nullable Instant closedAt) {}
}
