package com.uxplima.auction.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingCloser;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingKind;

public final class ExpireListings {

    private final ListingCloser closer;
    private final EndListing ending;
    private final CloseAuction auctions;
    private final HouseLock lock;
    private final HouseRules rules;

    public ExpireListings(
            ListingCloser closer, EndListing ending, CloseAuction auctions, HouseLock lock, HouseRules rules) {
        this.closer = Objects.requireNonNull(closer, "closer");
        this.ending = Objects.requireNonNull(ending, "ending");
        this.auctions = Objects.requireNonNull(auctions, "auctions");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public record Swept(int ended, int sold) {}

    public Swept run(Instant now) {
        Objects.requireNonNull(now, "now");
        if (lock.isLocked()) {
            return new Swept(0, 0);
        }
        List<Listing> due = closer.expiredAt(now, rules.expiryBatchSize());
        int ended = 0;
        int sold = 0;
        for (Listing listing : due) {
            if (listing.kind() == ListingKind.BIDDING) {
                CloseAuction.Outcome outcome = auctions.run(listing.id(), now);
                if (outcome instanceof CloseAuction.Outcome.Sold) {
                    sold++;
                } else if (outcome instanceof CloseAuction.Outcome.NobodyBid) {
                    ended++;
                }
                continue;
            }
            if (ending.expire(listing.id(), now) instanceof EndListing.Outcome.Ended) {
                ended++;
            }
        }
        return new Swept(ended, sold);
    }
}
