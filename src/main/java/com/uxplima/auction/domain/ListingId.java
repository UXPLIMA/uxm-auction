package com.uxplima.auction.domain;

import java.util.Objects;
import java.util.UUID;

public record ListingId(UUID value) {

    public ListingId {
        Objects.requireNonNull(value, "value");
    }

    public static ListingId random() {
        return new ListingId(UUID.randomUUID());
    }

    public static ListingId parse(String text) {
        Objects.requireNonNull(text, "text");
        return new ListingId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
