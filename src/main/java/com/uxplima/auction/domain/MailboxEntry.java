package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.Money;
import org.jspecify.annotations.Nullable;

public record MailboxEntry(
        MailboxId id,
        UUID owner,
        MailboxState state,
        MailboxReason reason,
        int units,
        @Nullable Money money,
        Instant createdAt,
        @Nullable Instant claimedAt) {

    public MailboxEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(createdAt, "createdAt");
        if (units < 0) {
            throw new IllegalArgumentException("units must not be negative, got: " + units);
        }
        if ((money == null) == (units == 0)) {
            throw new IllegalArgumentException("a mailbox row holds an item or money, never both and never neither");
        }
    }

    public Optional<Money> amount() {
        return Optional.ofNullable(money);
    }

    public boolean holdsAnItem() {
        return money == null;
    }

    public Optional<Instant> claimedOn() {
        return Optional.ofNullable(claimedAt);
    }
}
