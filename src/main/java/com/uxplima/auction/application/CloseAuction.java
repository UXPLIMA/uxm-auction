package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.auction.application.port.BidLedger;
import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.application.port.Whispers;
import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.Money;

public final class CloseAuction {

    private final ListingRepository listings;
    private final BidLedger bids;
    private final EscrowLedger escrow;
    private final Mailbox mailbox;
    private final Currencies currencies;
    private final Payout payout;
    private final EndListing ending;
    private final Notices notices;
    private final Whispers told;

    public CloseAuction(
            ListingRepository listings,
            BidLedger bids,
            EscrowLedger escrow,
            Mailbox mailbox,
            Currencies currencies,
            Payout payout,
            EndListing ending,
            Notices notices,
            Whispers told) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.bids = Objects.requireNonNull(bids, "bids");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.payout = Objects.requireNonNull(payout, "payout");
        this.ending = Objects.requireNonNull(ending, "ending");
        this.notices = Objects.requireNonNull(notices, "notices");
        this.told = Objects.requireNonNull(told, "told");
    }

    public sealed interface Removed {

        record Off(Listing listing, int returned, Optional<Bid> refunded) implements Removed {}

        record Gone() implements Removed {}

        record NotAnAuction() implements Removed {}
    }

    public sealed interface Outcome {

        record Sold(Bid winner, Money earned, MailboxId delivery) implements Outcome {}

        record NobodyBid(int returned) implements Outcome {}

        record Gone() implements Outcome {}

        record NotAnAuction() implements Outcome {}

        record NotYet(Instant endsAt) implements Outcome {}
    }

    public Removed remove(ListingId id, String operator, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(now, "now");

        Optional<Listing> found = listings.byId(id).filter(listing -> listing.state() == ListingState.ACTIVE);
        if (found.isEmpty()) {
            return new Removed.Gone();
        }
        if (found.get().kind() != ListingKind.BIDDING) {
            return new Removed.NotAnAuction();
        }
        Optional<Bid> refunded = giveTheMoneyBack(id, now);
        EndListing.Outcome ended = ending.remove(id, operator, now);
        if (ended instanceof EndListing.Outcome.Ended off) {
            return new Removed.Off(off.listing(), off.returned(), refunded);
        }
        return new Removed.Gone();
    }

    private Optional<Bid> giveTheMoneyBack(ListingId id, Instant now) {
        Optional<Bid> leader = bids.refundLeader(id, now);
        if (leader.isEmpty()) {
            return Optional.empty();
        }
        Bid bid = leader.get();
        if (!escrow.release(bid.escrow(), now)) {
            return Optional.empty();
        }
        Optional<Currency> currency = currencies.byId(bid.amount().currency());
        if (currency.isEmpty()
                || !currency.get().paysOffline()
                || !currency.get().give(bid.bidder(), bid.amount())) {
            mailbox.putMoney(bid.bidder(), bid.amount(), MailboxReason.BID_REFUND, now);
        }
        return leader;
    }

    public Outcome run(ListingId id, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");

        Optional<Listing> found = listings.byId(id).filter(listing -> listing.state() == ListingState.ACTIVE);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        Listing listing = found.get();
        if (listing.kind() != ListingKind.BIDDING) {
            return new Outcome.NotAnAuction();
        }
        if (listing.expiresAt().isAfter(now)) {
            return new Outcome.NotYet(listing.expiresAt());
        }

        Optional<Bid> leader = bids.leaderOf(id);
        if (leader.isEmpty()) {
            EndListing.Outcome expired = ending.expire(id, now);
            if (expired instanceof EndListing.Outcome.Ended ended) {
                return new Outcome.NobodyBid(ended.returned());
            }
            return new Outcome.Gone();
        }

        Bid winner = leader.get();
        BidLedger.Ended ended = bids.award(id, winner.id(), "the house", now);
        if (!(ended instanceof BidLedger.Ended.Won won)) {
            return new Outcome.Gone();
        }
        Money earned = payTheSeller(listing, won.bid(), now);
        notices.sold(listing, listing.remaining(), won.bid().amount(), won.bid().bidderName());
        told.won(won.bid().bidder(), listing);
        return new Outcome.Sold(won.bid(), earned, won.delivery());
    }

    private Money payTheSeller(Listing listing, Bid winner, Instant now) {
        Money nothing = Money.zero(winner.amount().currency());
        if (!(listing.seller() instanceof Seller.Player seller)) {
            return nothing;
        }
        if (!escrow.payOut(winner.escrow(), seller.id(), now)) {
            return nothing;
        }
        return payout.toSeller(seller.id(), winner.amount(), listing.id().toString(), now);
    }
}
