package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmlib.condition.currency.Money;

public record Listing(
        ListingId id,
        ListingKind kind,
        Seller seller,
        ListedItem item,
        Money unitPrice,
        int amount,
        int remaining,
        boolean retail,
        ListingState state,
        Instant createdAt,
        Instant expiresAt) {

    public Listing {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(item, "item");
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
        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }
        if (kind == ListingKind.BIDDING && retail) {
            throw new IllegalArgumentException("a bidding listing cannot be sold in parts");
        }
    }

    public Money priceOf(int units) {
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least 1, got: " + units);
        }
        return unitPrice.times(units);
    }

    public Money priceOfRest() {
        return priceOf(remaining);
    }

    public int purchasableUnits(int wanted) {
        if (wanted < 1 || remaining == 0 || state != ListingState.ACTIVE) {
            return 0;
        }
        if (retail) {
            return Math.min(wanted, remaining);
        }
        return wanted >= remaining ? remaining : 0;
    }

    public boolean isSoldOut() {
        return remaining == 0;
    }

    public boolean isExpiredAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return !now.isBefore(expiresAt);
    }

    public Listing less(int units) {
        if (units < 1 || units > remaining) {
            throw new IllegalArgumentException("units must be between 1 and " + remaining + ", got: " + units);
        }
        int left = remaining - units;
        ListingState next = left == 0 ? ListingState.SOLD : state;
        return new Listing(id, kind, seller, item, unitPrice, amount, left, retail, next, createdAt, expiresAt);
    }
}
