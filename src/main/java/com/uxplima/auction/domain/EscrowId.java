package com.uxplima.auction.domain;

import java.util.Objects;
import java.util.UUID;

public record EscrowId(UUID value) {

    public EscrowId {
        Objects.requireNonNull(value, "value");
    }

    public static EscrowId random() {
        return new EscrowId(UUID.randomUUID());
    }

    public static EscrowId parse(String text) {
        Objects.requireNonNull(text, "text");
        return new EscrowId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
