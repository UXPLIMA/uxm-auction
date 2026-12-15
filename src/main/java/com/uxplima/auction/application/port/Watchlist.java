package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.Watch;
import com.uxplima.auction.domain.WatchId;

public interface Watchlist {

    Watch add(
            UUID owner,
            String ownerName,
            ItemIdentity wanted,
            MatchStrictness strictness,
            String itemName,
            Instant now);

    Optional<Watch> byId(WatchId id);

    boolean forget(WatchId id, UUID owner);

    List<Watch> of(UUID owner);

    int countOf(UUID owner);

    List<Watch> waitingFor(ItemIdentity listed, int limit);

    Optional<Watch> find(UUID owner, ItemIdentity wanted, MatchStrictness strictness);
}
