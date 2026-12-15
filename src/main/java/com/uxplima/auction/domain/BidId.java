package com.uxplima.auction.domain;

import java.util.Objects;
import java.util.UUID;

public record BidId(UUID value) {

    public BidId {
        Objects.requireNonNull(value, "value");
    }

    public static BidId random() {
        return new BidId(UUID.randomUUID());
    }

    public static BidId parse(String text) {
        Objects.requireNonNull(text, "text");
        return new BidId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
