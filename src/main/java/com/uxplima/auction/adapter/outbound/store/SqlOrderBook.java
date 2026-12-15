package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.MailboxState;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import org.jspecify.annotations.Nullable;

public final class SqlOrderBook implements OrderBook {

    private final Database database;
    private final Sql sql;
    private final Tables tables;

    public SqlOrderBook(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public void insert(BuyOrder order, EscrowId escrow) {
        Objects.requireNonNull(order, "order");
        Objects.requireNonNull(escrow, "escrow");
        sql.update(
                "INSERT INTO " + tables.order()
                        + " (id, buyer, buyer_name, material, hash_enchanted, hash_exact, strictness, currency,"
                        + " unit_price, unit_price_sort, amount, remaining, auto_fill, escrow_id, state,"
                        + " created_at, expires_at, closed_at, closed_by)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL, NULL)",
                bind -> {
                    bind.setString(1, order.id().value().toString());
                    bind.setString(2, order.buyer().toString());
                    bind.setString(3, order.buyerName());
                    bind.setString(4, order.wanted().material());
                    bind.setString(5, order.wanted().enchanted().value());
                    bind.setString(6, order.wanted().exact().value());
                    bind.setString(7, order.strictness().name());
                    bind.setString(8, order.unitPrice().currency().value());
                    bind.setString(9, order.unitPrice().amount().toPlainString());
                    bind.setDouble(10, order.unitPrice().amount().doubleValue());
                    bind.setInt(11, order.amount());
                    bind.setInt(12, order.remaining());
                    bind.setInt(13, order.autoFill() ? 1 : 0);
                    bind.setString(14, escrow.value().toString());
                    bind.setString(15, order.state().name());
                    bind.setLong(16, order.createdAt().toEpochMilli());
                    bind.setLong(17, order.expiresAt().toEpochMilli());
                });
    }

    @Override
    public Optional<BuyOrder> byId(OrderId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                "SELECT " + OrderRows.COLUMNS + " FROM " + tables.order() + " WHERE id = ?",
                bind -> bind.setString(1, id.value().toString()),
                OrderRows::read);
    }

    @Override
    public Optional<EscrowId> escrowOf(OrderId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                "SELECT escrow_id FROM " + tables.order() + " WHERE id = ?",
                bind -> bind.setString(1, id.value().toString()),
                row -> new EscrowId(UUID.fromString(row.getString("escrow_id"))));
    }

    @Override
    public void moveEscrow(OrderId id, EscrowId escrow) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(escrow, "escrow");
        sql.update("UPDATE " + tables.order() + " SET escrow_id = ? WHERE id = ?", bind -> {
            bind.setString(1, escrow.value().toString());
            bind.setString(2, id.value().toString());
        });
    }

    @Override
    public List<BuyOrder> openOf(UUID buyer) {
        Objects.requireNonNull(buyer, "buyer");
        return sql.query(
                "SELECT " + OrderRows.COLUMNS + " FROM " + tables.order()
                        + " WHERE buyer = ? AND state = ? ORDER BY created_at DESC",
                bind -> {
                    bind.setString(1, buyer.toString());
                    bind.setString(2, OrderState.OPEN.name());
                },
                OrderRows::read);
    }

    @Override
    public int countOpenOf(UUID buyer) {
        Objects.requireNonNull(buyer, "buyer");
        return sql.queryFirst(
                        "SELECT COUNT(*) AS total FROM " + tables.order() + " WHERE buyer = ? AND state = ?",
                        bind -> {
                            bind.setString(1, buyer.toString());
                            bind.setString(2, OrderState.OPEN.name());
                        },
                        row -> row.getInt("total"))
                .orElse(0);
    }

    @Override
    public List<BuyOrder> matching(ListedItem item, Money listedPrice, int limit) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(listedPrice, "listedPrice");
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1, got: " + limit);
        }
        return sql.query(
                "SELECT " + OrderRows.COLUMNS + " FROM " + tables.order()
                        + " WHERE state = ? AND remaining > 0 AND currency = ? AND unit_price_sort >= ?"
                        + " AND ((strictness = ? AND material = ?)"
                        + " OR (strictness = ? AND hash_enchanted = ?)"
                        + " OR (strictness = ? AND hash_exact = ?))"
                        + " ORDER BY unit_price_sort DESC, created_at LIMIT ?",
                bind -> {
                    bind.setString(1, OrderState.OPEN.name());
                    bind.setString(2, listedPrice.currency().value());
                    bind.setDouble(3, listedPrice.amount().doubleValue());
                    bind.setString(4, MatchStrictness.MATERIAL.name());
                    bind.setString(5, item.material());
                    bind.setString(6, MatchStrictness.ENCHANTED.name());
                    bind.setString(7, item.identity().enchanted().value());
                    bind.setString(8, MatchStrictness.EXACT.name());
                    bind.setString(9, item.identity().exact().value());
                    bind.setInt(10, limit);
                },
                OrderRows::read);
    }

    @Override
    public Filled take(OrderId id, int units, Instant now) {
        return decrease(id, units, null, now);
    }

    @Override
    public Filled fill(OrderId id, int units, byte[] itemData, Instant now) {
        return decrease(id, units, Objects.requireNonNull(itemData, "itemData"), now);
    }

    private Filled decrease(OrderId id, int units, byte @Nullable [] itemData, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least 1, got: " + units);
        }

        return database.transaction(tx -> {
            Optional<BuyOrder> before = tx.queryFirst(
                    "SELECT " + OrderRows.COLUMNS + " FROM " + tables.order() + " WHERE id = ?",
                    bind -> bind.setString(1, id.value().toString()),
                    OrderRows::read);
            if (before.isEmpty()) {
                return new Filled.Gone();
            }
            int taken = tx.update(
                    "UPDATE " + tables.order()
                            + " SET state = CASE WHEN remaining - ? = 0 THEN ? ELSE state END,"
                            + " closed_at = CASE WHEN remaining - ? = 0 THEN ? ELSE closed_at END,"
                            + " remaining = remaining - ? WHERE id = ? AND state = ? AND remaining >= ?",
                    bind -> {
                        bind.setInt(1, units);
                        bind.setString(2, OrderState.FILLED.name());
                        bind.setInt(3, units);
                        bind.setLong(4, now.toEpochMilli());
                        bind.setInt(5, units);
                        bind.setString(6, id.value().toString());
                        bind.setString(7, OrderState.OPEN.name());
                        bind.setInt(8, units);
                    });
            if (taken == 0) {
                BuyOrder order = before.get();
                return order.state() == OrderState.OPEN ? new Filled.NotEnough(order.remaining()) : new Filled.Gone();
            }
            if (itemData == null) {
                return new Filled.Taken(before.get(), units, Optional.empty());
            }
            MailboxId delivery = MailboxId.random();
            tx.update(
                    "INSERT INTO " + tables.mailbox()
                            + " (id, owner, state, reason, units, item_data, currency, amount, created_at, claimed_at)"
                            + " VALUES (?, ?, ?, ?, ?, ?, NULL, NULL, ?, NULL)",
                    bind -> {
                        bind.setString(1, delivery.toString());
                        bind.setString(2, before.get().buyer().toString());
                        bind.setString(3, MailboxState.WAITING.name());
                        bind.setString(4, MailboxReason.ORDER_FILLED.name());
                        bind.setInt(5, units);
                        bind.setBytes(6, itemData);
                        bind.setLong(7, now.toEpochMilli());
                    });
            return new Filled.Taken(before.get(), units, Optional.of(delivery));
        });
    }

    @Override
    public Closed close(OrderId id, OrderState into, String by, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(into, "into");
        Objects.requireNonNull(by, "by");
        Objects.requireNonNull(now, "now");
        if (into == OrderState.OPEN || into == OrderState.FILLED) {
            throw new IllegalArgumentException("an order is not closed into " + into);
        }

        return database.transaction(tx -> {
            Optional<BuyOrder> before = tx.queryFirst(
                    "SELECT " + OrderRows.COLUMNS + " FROM " + tables.order() + " WHERE id = ?",
                    bind -> bind.setString(1, id.value().toString()),
                    OrderRows::read);
            if (before.isEmpty()) {
                return new Closed.Gone();
            }
            int won = tx.update(
                    "UPDATE " + tables.order() + " SET state = ?, closed_at = ?, closed_by = ?"
                            + " WHERE id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, into.name());
                        bind.setLong(2, now.toEpochMilli());
                        bind.setString(3, by);
                        bind.setString(4, id.value().toString());
                        bind.setString(5, OrderState.OPEN.name());
                    });
            if (won == 0) {
                return new Closed.Gone();
            }
            return new Closed.Taken(before.get(), before.get().remaining());
        });
    }

    @Override
    public List<BuyOrder> expiredAt(Instant now, int limit) {
        Objects.requireNonNull(now, "now");
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1, got: " + limit);
        }
        return sql.query(
                "SELECT " + OrderRows.COLUMNS + " FROM " + tables.order()
                        + " WHERE state = ? AND expires_at <= ? ORDER BY expires_at LIMIT ?",
                bind -> {
                    bind.setString(1, OrderState.OPEN.name());
                    bind.setLong(2, now.toEpochMilli());
                    bind.setInt(3, limit);
                },
                OrderRows::read);
    }
}
