package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmlib.condition.currency.Money;

public record PricePoint(ItemFingerprint item, String material, Money total, int units, Instant happenedAt) {

    public PricePoint {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(happenedAt, "happenedAt");
        if (material.isBlank()) {
            throw new IllegalArgumentException("material must not be blank");
        }
        if (units < 1) {
            throw new IllegalArgumentException("a sale moves at least one item, got: " + units);
        }
    }

    public Money perUnit() {
        return total.dividedBy(units);
    }
}
