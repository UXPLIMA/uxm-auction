package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.Money;

public record Bid(
        BidId id,
        ListingId listing,
        UUID bidder,
        String bidderName,
        Money amount,
        EscrowId escrow,
        BidState state,
        Instant placedAt) {

    public Bid {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(escrow, "escrow");
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(bidder, "bidder");
        Objects.requireNonNull(bidderName, "bidderName");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(placedAt, "placedAt");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("a bid must be more than zero");
        }
    }

    public boolean isBeatenBy(Money offer, Money step) {
        Objects.requireNonNull(offer, "offer");
        Objects.requireNonNull(step, "step");
        if (!offer.currency().equals(amount.currency())) {
            return false;
        }
        return offer.isAtLeast(amount.plus(step));
    }
}
