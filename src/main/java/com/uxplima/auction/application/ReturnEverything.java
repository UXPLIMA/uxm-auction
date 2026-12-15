package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingKind;

public final class ReturnEverything {

    private final ListingRepository listings;
    private final OrderBook orders;
    private final CloseAuction auctions;
    private final EndListing ending;
    private final CancelBuyOrder cancelling;

    public ReturnEverything(
            ListingRepository listings,
            OrderBook orders,
            CloseAuction auctions,
            EndListing ending,
            CancelBuyOrder cancelling) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.orders = Objects.requireNonNull(orders, "orders");
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.ending = Objects.requireNonNull(ending, "ending");
        this.cancelling = Objects.requireNonNull(cancelling, "cancelling");
    }

    public record Given(int listings, int orders) {

        public boolean isNothing() {
            return listings == 0 && orders == 0;
        }
    }

    public Given run(UUID player, String operator, Instant now) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(now, "now");

        int off = 0;
        for (Listing listing : listings.activeOf(player)) {
            if (took(listing, operator, now)) {
                off++;
            }
        }
        int out = 0;
        for (BuyOrder order : orders.openOf(player)) {
            if (cancelling.remove(order.id(), operator, now) instanceof CancelBuyOrder.Outcome.Cancelled) {
                out++;
            }
        }
        return new Given(off, out);
    }

    private boolean took(Listing listing, String operator, Instant now) {
        if (listing.kind() == ListingKind.BIDDING) {
            return auctions.remove(listing.id(), operator, now) instanceof CloseAuction.Removed.Off;
        }
        return ending.remove(listing.id(), operator, now) instanceof EndListing.Outcome.Ended;
    }
}
