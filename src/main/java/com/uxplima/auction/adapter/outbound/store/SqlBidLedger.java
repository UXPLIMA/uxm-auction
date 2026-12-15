package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.BidLedger;
import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.BidId;
import com.uxplima.auction.domain.BidState;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.MailboxState;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import com.uxplima.uxmlib.storage.sql.TxSql;

public final class SqlBidLedger implements BidLedger {

    private final Database database;
    private final Sql sql;
    private final Tables tables;

    public SqlBidLedger(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Optional<Bid> leaderOf(ListingId listing) {
        Objects.requireNonNull(listing, "listing");
        return sql.queryFirst(
                "SELECT " + BidRows.COLUMNS + " FROM " + tables.bid() + " WHERE listing_id = ? AND state = ?",
                bind -> {
                    bind.setString(1, listing.toString());
                    bind.setString(2, BidState.LEADING.name());
                },
                BidRows::read);
    }

    @Override
    public List<Bid> of(ListingId listing) {
        Objects.requireNonNull(listing, "listing");
        return sql.query(
                "SELECT " + BidRows.COLUMNS + " FROM " + tables.bid() + " WHERE listing_id = ? ORDER BY placed_at DESC",
                bind -> bind.setString(1, listing.toString()),
                BidRows::read);
    }

    @Override
    public List<Bid> leadingOf(UUID bidder) {
        Objects.requireNonNull(bidder, "bidder");
        return sql.query(
                "SELECT " + BidRows.COLUMNS + " FROM " + tables.bid()
                        + " WHERE bidder = ? AND state = ? ORDER BY placed_at DESC",
                bind -> {
                    bind.setString(1, bidder.toString());
                    bind.setString(2, BidState.LEADING.name());
                },
                BidRows::read);
    }

    @Override
    public Placed place(Bid bid, Money step) {
        Objects.requireNonNull(bid, "bid");
        Objects.requireNonNull(step, "step");
        if (bid.state() != BidState.LEADING) {
            throw new IllegalArgumentException("a bid is placed leading, got: " + bid.state());
        }
        try {
            return database.transaction(tx -> {
                Optional<Bid> leader = tx.queryFirst(
                        "SELECT " + BidRows.COLUMNS + " FROM " + tables.bid() + " WHERE listing_id = ? AND state = ?",
                        bind -> {
                            bind.setString(1, bid.listing().toString());
                            bind.setString(2, BidState.LEADING.name());
                        },
                        BidRows::read);
                if (leader.isPresent()) {
                    Bid beaten = leader.get();
                    if (!beaten.isBeatenBy(bid.amount(), step)) {
                        return new Placed.Outbid(beaten);
                    }
                    int demoted = tx.update(
                            "UPDATE " + tables.bid() + " SET state = ?, leader_slot = ?, closed_at = ?"
                                    + " WHERE id = ? AND state = ?",
                            bind -> {
                                bind.setString(1, BidState.REFUNDED.name());
                                bind.setString(2, beaten.id().value().toString());
                                bind.setLong(3, bid.placedAt().toEpochMilli());
                                bind.setString(4, beaten.id().value().toString());
                                bind.setString(5, BidState.LEADING.name());
                            });
                    if (demoted == 0) {
                        return new Placed.Outbid(beaten);
                    }
                }
                insert(tx, bid);
                return new Placed.Taken(bid, leader);
            });
        } catch (RuntimeException refused) {
            Optional<Bid> leader = leaderOf(bid.listing());
            if (leader.isPresent() && !leader.get().id().equals(bid.id())) {
                return new Placed.Outbid(leader.get());
            }
            throw refused;
        }
    }

    @Override
    public Optional<Bid> refundLeader(ListingId listing, Instant now) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(now, "now");
        Optional<Bid> leader = leaderOf(listing);
        if (leader.isEmpty()) {
            return Optional.empty();
        }
        Bid bid = leader.get();
        int given = sql.update(
                "UPDATE " + tables.bid() + " SET state = ?, leader_slot = ?, closed_at = ?"
                        + " WHERE id = ? AND state = ?",
                bind -> {
                    bind.setString(1, BidState.REFUNDED.name());
                    bind.setString(2, bid.id().value().toString());
                    bind.setLong(3, now.toEpochMilli());
                    bind.setString(4, bid.id().value().toString());
                    bind.setString(5, BidState.LEADING.name());
                });
        return given == 1 ? Optional.of(bid) : Optional.empty();
    }

    @Override
    public Ended award(ListingId listing, BidId winner, String by, Instant now) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(by, "by");
        Objects.requireNonNull(now, "now");

        return database.transaction(tx -> {
            Optional<Bid> won = tx.queryFirst(
                    "SELECT " + BidRows.COLUMNS + " FROM " + tables.bid() + " WHERE id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, winner.value().toString());
                        bind.setString(2, BidState.LEADING.name());
                    },
                    BidRows::read);
            if (won.isEmpty()) {
                return new Ended.Gone();
            }
            int closed = tx.update(
                    "UPDATE " + tables.listing() + " SET state = ?, closed_at = ?, closed_by = ?"
                            + " WHERE id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, ListingState.SOLD.name());
                        bind.setLong(2, now.toEpochMilli());
                        bind.setString(3, by);
                        bind.setString(4, listing.toString());
                        bind.setString(5, ListingState.ACTIVE.name());
                    });
            if (closed == 0) {
                return new Ended.Gone();
            }
            Bid bid = won.get();
            int marked = tx.update(
                    "UPDATE " + tables.bid() + " SET state = ?, leader_slot = ?, closed_at = ?"
                            + " WHERE id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, BidState.WON.name());
                        bind.setString(2, bid.id().value().toString());
                        bind.setLong(3, now.toEpochMilli());
                        bind.setString(4, bid.id().value().toString());
                        bind.setString(5, BidState.LEADING.name());
                    });
            if (marked == 0) {
                throw new IllegalStateException("the leading bid moved while its listing was closing");
            }

            MailboxId delivery = MailboxId.random();
            tx.update(
                    "INSERT INTO " + tables.mailbox()
                            + " (id, owner, state, reason, units, item_data, currency, amount, created_at, claimed_at)"
                            + " SELECT ?, ?, ?, ?, remaining, item_data, NULL, NULL, ?, NULL FROM " + tables.listing()
                            + " WHERE id = ?",
                    bind -> {
                        bind.setString(1, delivery.toString());
                        bind.setString(2, bid.bidder().toString());
                        bind.setString(3, MailboxState.WAITING.name());
                        bind.setString(4, MailboxReason.SALE.name());
                        bind.setLong(5, now.toEpochMilli());
                        bind.setString(6, listing.toString());
                    });
            tx.update(
                    "INSERT INTO " + tables.sale()
                            + " (delivery_id, listing_id, buyer, buyer_name, units, currency, total, state,"
                            + " claimed_at, closed_at)"
                            + " SELECT ?, ?, ?, ?, remaining, ?, ?, ?, ?, ? FROM " + tables.listing()
                            + " WHERE id = ?",
                    bind -> {
                        bind.setString(1, delivery.toString());
                        bind.setString(2, listing.toString());
                        bind.setString(3, bid.bidder().toString());
                        bind.setString(4, bid.bidderName());
                        bind.setString(5, bid.amount().currency().value());
                        bind.setString(6, bid.amount().amount().toPlainString());
                        bind.setString(7, "SETTLED");
                        bind.setLong(8, now.toEpochMilli());
                        bind.setLong(9, now.toEpochMilli());
                        bind.setString(10, listing.toString());
                    });
            return new Ended.Won(bid, delivery);
        });
    }

    private void insert(TxSql tx, Bid bid) {
        tx.update(
                "INSERT INTO " + tables.bid()
                        + " (id, listing_id, bidder, bidder_name, currency, amount, amount_sort, escrow_id,"
                        + " leader_slot, state, placed_at, closed_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL)",
                bind -> {
                    bind.setString(1, bid.id().value().toString());
                    bind.setString(2, bid.listing().toString());
                    bind.setString(3, bid.bidder().toString());
                    bind.setString(4, bid.bidderName());
                    bind.setString(5, bid.amount().currency().value());
                    bind.setString(6, bid.amount().amount().toPlainString());
                    bind.setDouble(7, bid.amount().amount().doubleValue());
                    bind.setString(8, bid.escrow().value().toString());
                    bind.setString(9, bid.listing().toString());
                    bind.setString(10, bid.state().name());
                    bind.setLong(11, bid.placedAt().toEpochMilli());
                });
    }
}
