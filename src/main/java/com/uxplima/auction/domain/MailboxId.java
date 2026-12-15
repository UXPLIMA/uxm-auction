package com.uxplima.auction.domain;

import java.util.Objects;
import java.util.UUID;

public record MailboxId(UUID value) {

    public MailboxId {
        Objects.requireNonNull(value, "value");
    }

    public static MailboxId random() {
        return new MailboxId(UUID.randomUUID());
    }

    public static MailboxId parse(String text) {
        Objects.requireNonNull(text, "text");
        return new MailboxId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
