package com.uxplima.auction.domain;

import java.util.Objects;
import java.util.UUID;

public record WatchId(UUID value) {

    public WatchId {
        Objects.requireNonNull(value, "value");
    }

    public static WatchId random() {
        return new WatchId(UUID.randomUUID());
    }

    public static WatchId parse(String text) {
        Objects.requireNonNull(text, "text");
        return new WatchId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
