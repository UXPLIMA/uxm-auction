package com.uxplima.auction.application.port;

import java.util.UUID;

import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.Money;

public interface Whispers {

    void beaten(UUID bidder, Money leading);

    void won(UUID bidder, Listing listing);

    void watched(UUID watcher, Listing listing);

    static Whispers silent() {
        return new Whispers() {

            @Override
            public void beaten(UUID bidder, Money leading) {}

            @Override
            public void won(UUID bidder, Listing listing) {}

            @Override
            public void watched(UUID watcher, Listing listing) {}
        };
    }
}
