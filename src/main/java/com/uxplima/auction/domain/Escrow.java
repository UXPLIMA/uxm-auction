package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.Money;
import org.jspecify.annotations.Nullable;

public record Escrow(
        EscrowId id,
        UUID owner,
        Money amount,
        EscrowPurpose purpose,
        String reference,
        EscrowState state,
        @Nullable UUID payee,
        Instant heldAt,
        @Nullable Instant closedAt) {

    public Escrow {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(purpose, "purpose");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(heldAt, "heldAt");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("an escrow of nothing is not an escrow");
        }
    }

    public Optional<UUID> paidTo() {
        return Optional.ofNullable(payee);
    }
}
