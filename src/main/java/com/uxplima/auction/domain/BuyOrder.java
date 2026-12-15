package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.Money;

public record BuyOrder(
        OrderId id,
        UUID buyer,
        String buyerName,
        ItemIdentity wanted,
        MatchStrictness strictness,
        Money unitPrice,
        int amount,
        int remaining,
        boolean autoFill,
        OrderState state,
        Instant createdAt,
        Instant expiresAt) {

    public BuyOrder {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(buyer, "buyer");
        Objects.requireNonNull(buyerName, "buyerName");
        Objects.requireNonNull(wanted, "wanted");
        Objects.requireNonNull(strictness, "strictness");
        Objects.requireNonNull(unitPrice, "unitPrice");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be at least 1, got: " + amount);
        }
        if (remaining < 0 || remaining > amount) {
            throw new IllegalArgumentException("remaining must be between 0 and " + amount + ", got: " + remaining);
        }
        if (!unitPrice.isPositive()) {
            throw new IllegalArgumentException("unitPrice must be more than zero");
        }
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }
    }

    public Money escrowLeft() {
        return unitPrice.times(remaining);
    }

    public int fillableWith(int available) {
        if (available < 1 || state != OrderState.OPEN) {
            return 0;
        }
        return Math.min(available, remaining);
    }

    public boolean matches(ListedItem listed, Money listedPrice) {
        Objects.requireNonNull(listed, "listed");
        Objects.requireNonNull(listedPrice, "listedPrice");
        if (state != OrderState.OPEN || remaining == 0) {
            return false;
        }
        if (!unitPrice.currency().equals(listedPrice.currency())) {
            return false;
        }
        return listed.identity().matches(wanted, strictness) && unitPrice.isAtLeast(listedPrice);
    }

    public boolean isExpiredAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return !now.isBefore(expiresAt);
    }

    public BuyOrder less(int units) {
        if (units < 1 || units > remaining) {
            throw new IllegalArgumentException("units must be between 1 and " + remaining + ", got: " + units);
        }
        int left = remaining - units;
        OrderState next = left == 0 ? OrderState.FILLED : state;
        return new BuyOrder(
                id,
                buyer,
                buyerName,
                wanted,
                strictness,
                unitPrice,
                amount,
                left,
                autoFill,
                next,
                createdAt,
                expiresAt);
    }
}
