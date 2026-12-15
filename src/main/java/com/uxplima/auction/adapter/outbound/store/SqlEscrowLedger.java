package com.uxplima.auction.adapter.outbound.store;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.EscrowPurpose;
import com.uxplima.auction.domain.EscrowState;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import org.jspecify.annotations.Nullable;

public final class SqlEscrowLedger implements EscrowLedger {

    private final Database database;
    private final Sql sql;
    private final Tables tables;

    public SqlEscrowLedger(Database database, Tables tables) {
        this.database = Objects.requireNonNull(database, "database");
        this.sql = new Sql(database);
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Escrow hold(UUID owner, Money amount, EscrowPurpose purpose, String reference, Instant now) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(purpose, "purpose");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(now, "now");

        Escrow held =
                new Escrow(EscrowId.random(), owner, amount, purpose, reference, EscrowState.HELD, null, now, null);
        sql.update(insertion(), bind -> bind(bind, held));
        return held;
    }

    @Override
    public Optional<Escrow> byId(EscrowId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                "SELECT " + EscrowRows.COLUMNS + " FROM " + tables.escrow() + " WHERE id = ?",
                bind -> bind.setString(1, id.toString()),
                EscrowRows::read);
    }

    private String insertion() {
        return "INSERT INTO " + tables.escrow() + " (" + EscrowRows.COLUMNS + ")"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, NULL, ?, NULL)";
    }

    private static void bind(PreparedStatement bind, Escrow row) throws SQLException {
        bind.setString(1, row.id().toString());
        bind.setString(2, row.owner().toString());
        bind.setString(3, row.amount().currency().value());
        bind.setString(4, row.amount().amount().toPlainString());
        bind.setString(5, row.purpose().name());
        bind.setString(6, row.reference());
        bind.setString(7, row.state().name());
        bind.setLong(8, row.heldAt().toEpochMilli());
    }

    @Override
    public Paid payPart(EscrowId id, UUID payee, Money part, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(payee, "payee");
        Objects.requireNonNull(part, "part");
        Objects.requireNonNull(now, "now");

        return database.transaction(tx -> {
            Optional<Escrow> found = tx.queryFirst(
                    "SELECT " + EscrowRows.COLUMNS + " FROM " + tables.escrow() + " WHERE id = ?",
                    bind -> bind.setString(1, id.toString()),
                    EscrowRows::read);
            if (found.isEmpty() || found.get().state() != EscrowState.HELD) {
                return new Paid.Gone();
            }
            Escrow held = found.get();
            if (!part.currency().equals(held.amount().currency())) {
                throw new IllegalArgumentException("a part is paid in the currency of the row it comes from");
            }
            if (part.isMoreThan(held.amount())) {
                throw new IllegalArgumentException("a part cannot be more than the row holds: " + part);
            }
            int won = tx.update(
                    "UPDATE " + tables.escrow() + " SET state = ?, payee = ?, amount = ?, closed_at = ?"
                            + " WHERE id = ? AND state = ?",
                    bind -> {
                        bind.setString(1, EscrowState.PAID.name());
                        bind.setString(2, payee.toString());
                        bind.setString(3, part.amount().toPlainString());
                        bind.setLong(4, now.toEpochMilli());
                        bind.setString(5, id.toString());
                        bind.setString(6, EscrowState.HELD.name());
                    });
            if (won == 0) {
                return new Paid.Gone();
            }
            if (held.amount().equals(part)) {
                return new Paid.Whole();
            }
            Escrow rest = new Escrow(
                    EscrowId.random(),
                    held.owner(),
                    held.amount().minus(part),
                    held.purpose(),
                    held.reference(),
                    EscrowState.HELD,
                    null,
                    now,
                    null);
            tx.update(insertion(), bind -> bind(bind, rest));
            return new Paid.Part(rest);
        });
    }

    @Override
    public boolean release(EscrowId id, Instant now) {
        return close(id, EscrowState.RELEASED, null, now);
    }

    @Override
    public boolean payOut(EscrowId id, UUID payee, Instant now) {
        Objects.requireNonNull(payee, "payee");
        return close(id, EscrowState.PAID, payee, now);
    }

    @Override
    public List<Escrow> heldOf(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return sql.query(
                "SELECT " + EscrowRows.COLUMNS + " FROM " + tables.escrow() + " WHERE owner = ? AND state = ?"
                        + " ORDER BY held_at",
                bind -> {
                    bind.setString(1, owner.toString());
                    bind.setString(2, EscrowState.HELD.name());
                },
                EscrowRows::read);
    }

    @Override
    public List<Escrow> heldFor(String reference) {
        Objects.requireNonNull(reference, "reference");
        return sql.query(
                "SELECT " + EscrowRows.COLUMNS + " FROM " + tables.escrow() + " WHERE reference = ? AND state = ?"
                        + " ORDER BY held_at",
                bind -> {
                    bind.setString(1, reference);
                    bind.setString(2, EscrowState.HELD.name());
                },
                EscrowRows::read);
    }

    private boolean close(EscrowId id, EscrowState next, @Nullable UUID payee, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");
        int changed = sql.update(
                "UPDATE " + tables.escrow() + " SET state = ?, payee = ?, closed_at = ?"
                        + " WHERE id = ? AND state = ?",
                bind -> {
                    bind.setString(1, next.name());
                    bind.setString(2, payee == null ? null : payee.toString());
                    bind.setLong(3, now.toEpochMilli());
                    bind.setString(4, id.toString());
                    bind.setString(5, EscrowState.HELD.name());
                });
        return changed == 1;
    }
}
