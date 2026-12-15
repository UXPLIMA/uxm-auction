package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.EscrowPurpose;
import com.uxplima.auction.domain.EscrowState;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

final class EscrowRows {

    static final String COLUMNS = "id, owner, currency, amount, purpose, reference, state, payee, held_at, closed_at";

    private EscrowRows() {}

    static Escrow read(ResultSet row) throws SQLException {
        String payee = row.getString("payee");
        long closedAt = row.getLong("closed_at");
        boolean stillOpen = row.wasNull();
        return new Escrow(
                EscrowId.parse(row.getString("id")),
                UUID.fromString(row.getString("owner")),
                new Money(new CurrencyId(row.getString("currency")), new BigDecimal(row.getString("amount"))),
                EscrowPurpose.valueOf(row.getString("purpose")),
                row.getString("reference"),
                EscrowState.valueOf(row.getString("state")),
                payee == null ? null : UUID.fromString(payee),
                Instant.ofEpochMilli(row.getLong("held_at")),
                stillOpen ? null : Instant.ofEpochMilli(closedAt));
    }
}
