package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingCloser;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.Seller;

public final class EndListing {

    private final ListingRepository listings;
    private final ListingCloser closer;
    private final EscrowLedger escrow;
    private final HouseLock lock;
    private final HouseRules rules;

    public EndListing(
            ListingRepository listings, ListingCloser closer, EscrowLedger escrow, HouseLock lock, HouseRules rules) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.closer = Objects.requireNonNull(closer, "closer");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public sealed interface Outcome {

        record Ended(Listing listing, int returned) implements Outcome {}

        record Gone() implements Outcome {}

        record NotYours() implements Outcome {}

        record HouseIsLocked() implements Outcome {}

        record CancellingIsOff() implements Outcome {}

        record MoneyIsHeld(int rows) implements Outcome {}
    }

    public Outcome cancel(ListingId id, UUID seller, Instant now) {
        Objects.requireNonNull(seller, "seller");
        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }
        if (!rules.allowsCancelling()) {
            return new Outcome.CancellingIsOff();
        }
        Optional<Listing> found = alive(id);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        if (!(found.get().seller() instanceof Seller.Player owner)
                || !owner.id().equals(seller)) {
            return new Outcome.NotYours();
        }
        return end(id, ListingState.CANCELLED, MailboxReason.LISTING_CANCELLED, owner.name(), now);
    }

    public Outcome remove(ListingId id, String operator, Instant now) {
        Objects.requireNonNull(operator, "operator");
        if (alive(id).isEmpty()) {
            return new Outcome.Gone();
        }
        return end(id, ListingState.REMOVED, MailboxReason.LISTING_REMOVED, operator, now);
    }

    public Outcome expire(ListingId id, Instant now) {
        if (alive(id).isEmpty()) {
            return new Outcome.Gone();
        }
        return end(id, ListingState.EXPIRED, MailboxReason.LISTING_EXPIRED, "the house", now);
    }

    private Optional<Listing> alive(ListingId id) {
        Objects.requireNonNull(id, "id");
        return listings.byId(id).filter(listing -> listing.state() == ListingState.ACTIVE);
    }

    private Outcome end(ListingId id, ListingState into, MailboxReason reason, String by, Instant now) {
        int held = escrow.heldFor(id.toString()).size();
        if (held > 0) {
            return new Outcome.MoneyIsHeld(held);
        }
        ListingCloser.Closed closed = closer.close(id, into, reason, by, now);
        if (closed instanceof ListingCloser.Closed.Taken taken) {
            return new Outcome.Ended(taken.listing(), taken.returned());
        }
        return new Outcome.Gone();
    }
}
