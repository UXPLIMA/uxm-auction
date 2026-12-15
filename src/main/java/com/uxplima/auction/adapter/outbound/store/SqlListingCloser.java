package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.auction.application.port.ListingCloser;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.MailboxState;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlListingCloser implements ListingCloser {

    private final Database database;
    private final Sql sql;
    private final Tables tables;

    public SqlListingCloser(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Closed close(ListingId id, ListingState into, MailboxReason reason, String by, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(into, "into");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(by, "by");
        Objects.requireNonNull(now, "now");
        if (into == ListingState.ACTIVE || into == ListingState.SOLD) {
            throw new IllegalArgumentException("a listing is not closed into " + into);
        }

        return database.transaction(tx -> {
            Optional<Listing> before = tx.queryFirst(
                    "SELECT " + ListingRows.COLUMNS + " FROM " + tables.listing() + " WHERE id = ?",
                    bind -> bind.setString(1, id.toString()),
                    ListingRows::read);
            if (before.isEmpty()) {
                return new Closed.Gone();
            }
            int won = tx.update(
                    "UPDATE " + tables.listing() + " SET state = ?, closed_at = ?, closed_by = ?"
                            + " WHERE id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, into.name());
                        bind.setLong(2, now.toEpochMilli());
                        bind.setString(3, by);
                        bind.setString(4, id.toString());
                        bind.setString(5, ListingState.ACTIVE.name());
                    });
            if (won == 0) {
                return new Closed.Gone();
            }

            Listing listing = before.get();
            if (!(listing.seller() instanceof Seller.Player player) || listing.remaining() < 1) {
                return new Closed.Taken(listing, 0, Optional.empty());
            }
            MailboxId back = MailboxId.random();
            tx.update(
                    "INSERT INTO " + tables.mailbox()
                            + " (id, owner, state, reason, units, item_data, currency, amount, created_at, claimed_at)"
                            + " SELECT ?, ?, ?, ?, ?, item_data, NULL, NULL, ?, NULL FROM " + tables.listing()
                            + " WHERE id = ?",
                    bind -> {
                        bind.setString(1, back.toString());
                        bind.setString(2, player.id().toString());
                        bind.setString(3, MailboxState.WAITING.name());
                        bind.setString(4, reason.name());
                        bind.setInt(5, listing.remaining());
                        bind.setLong(6, now.toEpochMilli());
                        bind.setString(7, id.toString());
                    });
            return new Closed.Taken(listing, listing.remaining(), Optional.of(back));
        });
    }

    @Override
    public List<Listing> expiredAt(Instant now, int limit) {
        Objects.requireNonNull(now, "now");
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1, got: " + limit);
        }
        return sql.query(
                "SELECT " + ListingRows.COLUMNS + " FROM " + tables.listing()
                        + " WHERE state = ? AND expires_at <= ? ORDER BY expires_at LIMIT ?",
                bind -> {
                    bind.setString(1, ListingState.ACTIVE.name());
                    bind.setLong(2, now.toEpochMilli());
                    bind.setInt(3, limit);
                },
                ListingRows::read);
    }
}
