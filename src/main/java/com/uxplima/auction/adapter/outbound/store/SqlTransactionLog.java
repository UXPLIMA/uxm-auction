package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.TransactionLog;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.Transaction;
import com.uxplima.auction.domain.TransactionId;
import com.uxplima.auction.domain.TransactionKind;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import org.jspecify.annotations.Nullable;

public final class SqlTransactionLog implements TransactionLog {

    private static final String COLUMNS =
            "id, kind, actor, reference, reason, units, currency, amount, happened_at, restored_at";

    private final Sql sql;
    private final Tables tables;

    public SqlTransactionLog(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Transaction item(
            TransactionKind kind,
            UUID actor,
            String reference,
            MailboxReason reason,
            int units,
            byte[] itemData,
            Instant now) {
        Objects.requireNonNull(itemData, "itemData");
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least 1, got: " + units);
        }
        Transaction line =
                new Transaction(TransactionId.random(), kind, actor, reference, reason, units, null, now, null);
        insert(line, itemData);
        return line;
    }

    @Override
    public Transaction money(
            TransactionKind kind, UUID actor, String reference, MailboxReason reason, Money amount, Instant now) {
        Objects.requireNonNull(amount, "amount");
        Transaction line =
                new Transaction(TransactionId.random(), kind, actor, reference, reason, 0, amount, now, null);
        insert(line, null);
        return line;
    }

    @Override
    public List<Transaction> recent(int limit) {
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + tables.transaction() + " ORDER BY happened_at DESC, id DESC LIMIT ?",
                bind -> bind.setInt(1, atLeastOne(limit)),
                SqlTransactionLog::read);
    }

    @Override
    public List<Transaction> of(UUID actor, int limit) {
        Objects.requireNonNull(actor, "actor");
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + tables.transaction()
                        + " WHERE actor = ? ORDER BY happened_at DESC, id DESC LIMIT ?",
                bind -> {
                    bind.setString(1, actor.toString());
                    bind.setInt(2, atLeastOne(limit));
                },
                SqlTransactionLog::read);
    }

    @Override
    public Optional<Transaction> byId(TransactionId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                "SELECT " + COLUMNS + " FROM " + tables.transaction() + " WHERE id = ?",
                bind -> bind.setString(1, id.toString()),
                SqlTransactionLog::read);
    }

    @Override
    public Optional<byte[]> itemDataOf(TransactionId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                        "SELECT item_data FROM " + tables.transaction() + " WHERE id = ?",
                        bind -> bind.setString(1, id.toString()),
                        row -> Optional.ofNullable(row.getBytes("item_data")))
                .flatMap(found -> found);
    }

    @Override
    public boolean markRestored(TransactionId id, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");
        int changed = sql.update(
                "UPDATE " + tables.transaction() + " SET restored_at = ? WHERE id = ? AND restored_at IS NULL"
                        + " AND item_data IS NOT NULL",
                bind -> {
                    bind.setLong(1, now.toEpochMilli());
                    bind.setString(2, id.toString());
                });
        return changed == 1;
    }

    private void insert(Transaction line, byte @Nullable [] itemData) {
        sql.update(
                "INSERT INTO " + tables.transaction()
                        + " (id, item_data, kind, actor, reference, reason, units, currency, amount, happened_at,"
                        + " restored_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                bind -> {
                    bind.setString(1, line.id().toString());
                    bind.setBytes(2, itemData);
                    bind.setString(3, line.kind().name());
                    bind.setString(4, line.actor().toString());
                    bind.setString(5, line.reference());
                    bind.setString(6, line.reason().name());
                    bind.setInt(7, line.units());
                    bind.setString(
                            8,
                            line.amount().map(money -> money.currency().value()).orElse(null));
                    bind.setString(
                            9,
                            line.amount()
                                    .map(money -> money.amount().toPlainString())
                                    .orElse(null));
                    bind.setLong(10, line.happenedAt().toEpochMilli());
                    bind.setObject(11, null);
                });
    }

    private static int atLeastOne(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1, got: " + limit);
        }
        return limit;
    }

    private static Transaction read(ResultSet row) throws SQLException {
        String currency = row.getString("currency");
        String amount = row.getString("amount");
        long restoredAt = row.getLong("restored_at");
        boolean notRestored = row.wasNull();
        return new Transaction(
                TransactionId.parse(row.getString("id")),
                TransactionKind.valueOf(row.getString("kind")),
                UUID.fromString(row.getString("actor")),
                row.getString("reference"),
                MailboxReason.valueOf(row.getString("reason")),
                row.getInt("units"),
                currency == null || amount == null ? null : new Money(new CurrencyId(currency), new BigDecimal(amount)),
                Instant.ofEpochMilli(row.getLong("happened_at")),
                notRestored ? null : Instant.ofEpochMilli(restoredAt));
    }
}
