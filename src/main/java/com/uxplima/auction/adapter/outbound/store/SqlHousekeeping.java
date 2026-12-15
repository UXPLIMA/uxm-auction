package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.auction.application.port.Housekeeping;
import com.uxplima.auction.domain.BidState;
import com.uxplima.auction.domain.EscrowState;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxState;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlHousekeeping implements Housekeeping {

    private static final String SALE_CLAIMED = "CLAIMED";

    private final Sql sql;
    private final Tables tables;

    public SqlHousekeeping(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Deleted purge(Instant before) {
        Objects.requireNonNull(before, "before");
        long when = before.toEpochMilli();
        int bids = delete(tables.bid(), "closed_at", List.of(BidState.REFUNDED.name(), BidState.WON.name()), when);
        int escrow = delete(
                tables.escrow(), "closed_at", List.of(EscrowState.RELEASED.name(), EscrowState.PAID.name()), when);
        int sales = deleteExcept(tables.sale(), "closed_at", SALE_CLAIMED, when);
        int mailbox = delete(
                tables.mailbox(), "claimed_at", List.of(MailboxState.CLAIMED.name(), MailboxState.VOID.name()), when);
        int orders = deleteExcept(tables.order(), "closed_at", OrderState.OPEN.name(), when);
        int listings = deleteExcept(tables.listing(), "closed_at", ListingState.ACTIVE.name(), when);
        return new Deleted(listings, bids, orders, mailbox, sales, escrow);
    }

    private int delete(String table, String column, List<String> states, long when) {
        String places = String.join(", ", states.stream().map(state -> "?").toList());
        String statement = "DELETE FROM " + table + " WHERE state IN (" + places + ") AND " + column
                + " IS NOT NULL AND " + column + " < ?";
        return sql.update(statement, bind -> {
            int at = 1;
            for (String state : states) {
                bind.setString(at++, state);
            }
            bind.setLong(at, when);
        });
    }

    private int deleteExcept(String table, String column, String open, long when) {
        String statement =
                "DELETE FROM " + table + " WHERE state <> ? AND " + column + " IS NOT NULL AND " + column + " < ?";
        return sql.update(statement, bind -> {
            bind.setString(1, open);
            bind.setLong(2, when);
        });
    }
}
