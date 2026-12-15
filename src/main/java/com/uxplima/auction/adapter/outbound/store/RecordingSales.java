package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.application.port.PriceHistory;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.PricePoint;
import com.uxplima.uxmlib.condition.currency.Money;

public final class RecordingSales implements Notices {

    private final PriceHistory history;
    private final Supplier<Instant> clock;

    public RecordingSales(PriceHistory history, Supplier<Instant> clock) {
        this.history = Objects.requireNonNull(history, "history");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void listed(Listing listing) {}

    @Override
    public void sold(Listing listing, int units, Money total, String buyer) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(total, "total");
        if (units < 1) {
            return;
        }
        history.sold(new PricePoint(
                listing.item().identity().enchanted(),
                listing.item().material(),
                total,
                units,
                Objects.requireNonNull(clock.get(), "clock")));
    }

    @Override
    public void operator(String who, String move, String about) {}
}
