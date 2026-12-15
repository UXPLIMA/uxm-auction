package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.Money;
import org.jspecify.annotations.Nullable;

public record Transaction(
        TransactionId id,
        TransactionKind kind,
        UUID actor,
        String reference,
        MailboxReason reason,
        int units,
        @Nullable Money money,
        Instant happenedAt,
        @Nullable Instant restoredAt) {

    public Transaction {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(happenedAt, "happenedAt");
        if (units < 0) {
            throw new IllegalArgumentException("units must not be negative, got: " + units);
        }
        if ((money == null) == (units == 0)) {
            throw new IllegalArgumentException("a log line holds an item or money, never both and never neither");
        }
    }

    public boolean holdsAnItem() {
        return money == null;
    }

    public Optional<Money> amount() {
        return Optional.ofNullable(money);
    }

    public Optional<Instant> restoredOn() {
        return Optional.ofNullable(restoredAt);
    }
}
