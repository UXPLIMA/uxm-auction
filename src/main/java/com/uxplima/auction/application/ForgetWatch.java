package com.uxplima.auction.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.Watchlist;
import com.uxplima.auction.domain.Watch;
import com.uxplima.auction.domain.WatchId;

public final class ForgetWatch {

    private final Watchlist watches;

    public ForgetWatch(Watchlist watches) {
        this.watches = Objects.requireNonNull(watches, "watches");
    }

    public sealed interface Outcome {

        record Forgotten(Watch watch) implements Outcome {}

        record Gone() implements Outcome {}

        record NotYours() implements Outcome {}
    }

    public Outcome run(WatchId id, UUID owner) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");

        Optional<Watch> found = watches.byId(id);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        if (!found.get().owner().equals(owner)) {
            return new Outcome.NotYours();
        }
        return watches.forget(id, owner) ? new Outcome.Forgotten(found.get()) : new Outcome.Gone();
    }
}
