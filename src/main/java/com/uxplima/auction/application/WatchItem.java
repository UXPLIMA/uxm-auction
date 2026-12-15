package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.Watchlist;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.Watch;

public final class WatchItem {

    private final Watchlist watches;
    private final HouseRules rules;

    public WatchItem(Watchlist watches, HouseRules rules) {
        this.watches = Objects.requireNonNull(watches, "watches");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public sealed interface Outcome {

        record Watching(Watch watch) implements Outcome {}

        record Already(Watch watch) implements Outcome {}

        record TooMany(int limit) implements Outcome {}
    }

    public Outcome run(UUID owner, String name, ListedItem item, MatchStrictness strictness, Instant now) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(strictness, "strictness");
        Objects.requireNonNull(now, "now");

        return watches.find(owner, item.identity(), strictness)
                .<Outcome>map(Outcome.Already::new)
                .orElseGet(() -> write(owner, name, item, strictness, now));
    }

    private Outcome write(UUID owner, String name, ListedItem item, MatchStrictness strictness, Instant now) {
        OptionalInt limit = rules.maxWatchesPerPlayer();
        if (limit.isPresent() && watches.countOf(owner) >= limit.getAsInt()) {
            return new Outcome.TooMany(limit.getAsInt());
        }
        return new Outcome.Watching(watches.add(owner, name, item.identity(), strictness, item.plainName(), now));
    }
}
