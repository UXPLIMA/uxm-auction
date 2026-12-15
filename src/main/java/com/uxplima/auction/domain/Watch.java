package com.uxplima.auction.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Watch(
        WatchId id,
        UUID owner,
        String ownerName,
        ItemIdentity wanted,
        MatchStrictness strictness,
        String itemName,
        Instant createdAt) {

    public Watch {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(wanted, "wanted");
        Objects.requireNonNull(strictness, "strictness");
        Objects.requireNonNull(itemName, "itemName");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public boolean answeredBy(ItemIdentity listed) {
        Objects.requireNonNull(listed, "listed");
        return listed.matches(wanted, strictness);
    }
}
