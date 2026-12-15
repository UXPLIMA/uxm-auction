package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.SaleLedger;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxState;
import com.uxplima.auction.domain.Sale;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlSaleLedger implements SaleLedger {

    private static final String CLAIMED = "CLAIMED";

    private static final String SETTLED = "SETTLED";
    private static final String REVERTED = "REVERTED";

    private static final String REASON_SALE = "SALE";

    private final Database database;
    private final Sql sql;
    private final Tables tables;

    public SqlSaleLedger(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Claim claim(ListingId listing, int units, UUID buyer, String buyerName, Money total, Instant now) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(buyer, "buyer");
        Objects.requireNonNull(buyerName, "buyerName");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(now, "now");
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least 1, got: " + units);
        }

        return database.transaction(tx -> {
            int taken = tx.update(
                    "UPDATE " + tables.listing() + " SET state = CASE WHEN remaining - ? = 0 THEN ? ELSE state END,"
                            + " remaining = remaining - ? WHERE id = ? AND state = ? AND remaining >= ?",
                    bind -> {
                        bind.setInt(1, units);
                        bind.setString(2, ListingState.SOLD.name());
                        bind.setInt(3, units);
                        bind.setString(4, listing.toString());
                        bind.setString(5, ListingState.ACTIVE.name());
                        bind.setInt(6, units);
                    });
            if (taken == 0) {
                return refused(tx, listing);
            }

            MailboxId delivery = MailboxId.random();
            tx.update(
                    "INSERT INTO " + tables.mailbox()
                            + " (id, owner, state, reason, units, item_data, currency, amount, created_at, claimed_at)"
                            + " SELECT ?, ?, ?, ?, ?, item_data, NULL, NULL, ?, NULL FROM " + tables.listing()
                            + " WHERE id = ?",
                    bind -> {
                        bind.setString(1, delivery.toString());
                        bind.setString(2, buyer.toString());
                        bind.setString(3, MailboxState.PENDING.name());
                        bind.setString(4, REASON_SALE);
                        bind.setInt(5, units);
                        bind.setLong(6, now.toEpochMilli());
                        bind.setString(7, listing.toString());
                    });

            tx.update(
                    "INSERT INTO " + tables.sale()
                            + " (delivery_id, listing_id, buyer, buyer_name, units, currency, total, state,"
                            + " claimed_at, closed_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NULL)",
                    bind -> {
                        bind.setString(1, delivery.toString());
                        bind.setString(2, listing.toString());
                        bind.setString(3, buyer.toString());
                        bind.setString(4, buyerName);
                        bind.setInt(5, units);
                        bind.setString(6, total.currency().value());
                        bind.setString(7, total.amount().toPlainString());
                        bind.setString(8, CLAIMED);
                        bind.setLong(9, now.toEpochMilli());
                    });

            return new Claim.Taken(new Sale(listing, delivery, buyer, buyerName, units, total, now));
        });
    }

    @Override
    public void settle(Sale sale, Instant now) {
        Objects.requireNonNull(sale, "sale");
        Objects.requireNonNull(now, "now");
        database.inTransaction(tx -> {
            tx.update("UPDATE " + tables.mailbox() + " SET state = ? WHERE id = ? AND state = ?", bind -> {
                bind.setString(1, MailboxState.WAITING.name());
                bind.setString(2, sale.delivery().toString());
                bind.setString(3, MailboxState.PENDING.name());
            });
            tx.update(
                    "UPDATE " + tables.sale() + " SET state = ?, closed_at = ? WHERE delivery_id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, SETTLED);
                        bind.setLong(2, now.toEpochMilli());
                        bind.setString(3, sale.delivery().toString());
                        bind.setString(4, CLAIMED);
                    });
        });
    }

    @Override
    public void revert(Sale sale, Instant now) {
        Objects.requireNonNull(sale, "sale");
        Objects.requireNonNull(now, "now");
        database.inTransaction(tx -> {
            tx.update("UPDATE " + tables.listing() + " SET state = ?, remaining = remaining + ? WHERE id = ?", bind -> {
                bind.setString(1, ListingState.ACTIVE.name());
                bind.setInt(2, sale.units());
                bind.setString(3, sale.listing().toString());
            });
            tx.update("UPDATE " + tables.mailbox() + " SET state = ? WHERE id = ? AND state = ?", bind -> {
                bind.setString(1, MailboxState.VOID.name());
                bind.setString(2, sale.delivery().toString());
                bind.setString(3, MailboxState.PENDING.name());
            });
            tx.update(
                    "UPDATE " + tables.sale() + " SET state = ?, closed_at = ? WHERE delivery_id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, REVERTED);
                        bind.setLong(2, now.toEpochMilli());
                        bind.setString(3, sale.delivery().toString());
                        bind.setString(4, CLAIMED);
                    });
        });
    }

    @Override
    public void markPaid(Sale sale, Instant now) {
        mark("paid_at", sale, now);
    }

    @Override
    public void markSellerPaid(Sale sale, Instant now) {
        mark("seller_paid_at", sale, now);
    }

    private void mark(String column, Sale sale, Instant now) {
        Objects.requireNonNull(sale, "sale");
        Objects.requireNonNull(now, "now");
        sql.update("UPDATE " + tables.sale() + " SET " + column + " = ? WHERE delivery_id = ?", bind -> {
            bind.setLong(1, now.toEpochMilli());
            bind.setString(2, sale.delivery().toString());
        });
    }

    @Override
    public List<HalfSale> halfSales(Instant olderThan) {
        Objects.requireNonNull(olderThan, "olderThan");
        return sql.query(
                "SELECT delivery_id, listing_id, buyer, buyer_name, units, currency, total, claimed_at,"
                        + " paid_at, seller_paid_at FROM " + tables.sale()
                        + " WHERE state = ? AND claimed_at < ? ORDER BY claimed_at",
                bind -> {
                    bind.setString(1, CLAIMED);
                    bind.setLong(2, olderThan.toEpochMilli());
                },
                SqlSaleLedger::halfSale);
    }

    private static HalfSale halfSale(ResultSet row) throws SQLException {
        Sale sale = new Sale(
                ListingId.parse(row.getString("listing_id")),
                MailboxId.parse(row.getString("delivery_id")),
                UUID.fromString(row.getString("buyer")),
                row.getString("buyer_name"),
                row.getInt("units"),
                new Money(new CurrencyId(row.getString("currency")), new BigDecimal(row.getString("total"))),
                Instant.ofEpochMilli(row.getLong("claimed_at")));
        row.getLong("paid_at");
        boolean buyerPaid = !row.wasNull();
        row.getLong("seller_paid_at");
        boolean sellerPaid = !row.wasNull();
        return new HalfSale(sale, buyerPaid, sellerPaid);
    }

    private Claim refused(com.uxplima.uxmlib.storage.sql.TxSql tx, ListingId listing) {
        Optional<Integer> left = tx.queryFirst(
                "SELECT remaining FROM " + tables.listing() + " WHERE id = ? AND state = ?",
                bind -> {
                    bind.setString(1, listing.toString());
                    bind.setString(2, ListingState.ACTIVE.name());
                },
                row -> row.getInt("remaining"));
        return left.<Claim>map(Claim.NotEnough::new).orElseGet(Claim.Gone::new);
    }
}
