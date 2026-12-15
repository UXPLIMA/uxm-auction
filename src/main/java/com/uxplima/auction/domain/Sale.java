package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.Money;

public record Sale(
        ListingId listing,
        MailboxId delivery,
        UUID buyer,
        String buyerName,
        int units,
        Money total,
        Instant claimedAt) {

    public Sale {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(delivery, "delivery");
        Objects.requireNonNull(buyer, "buyer");
        Objects.requireNonNull(buyerName, "buyerName");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(claimedAt, "claimedAt");
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least 1, got: " + units);
        }
    }
}
