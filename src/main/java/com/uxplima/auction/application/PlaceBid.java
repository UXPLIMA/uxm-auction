package com.uxplima.auction.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.Approvals;
import com.uxplima.auction.application.port.BidLedger;
import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.Whispers;
import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.BidId;
import com.uxplima.auction.domain.BidState;
import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.EscrowPurpose;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class PlaceBid {

    private final ListingRepository listings;
    private final BidLedger bids;
    private final EscrowLedger escrow;
    private final Mailbox mailbox;
    private final Currencies currencies;
    private final HouseLock lock;
    private final HouseRules rules;
    private final Approvals asked;
    private final Whispers told;

    public PlaceBid(
            ListingRepository listings,
            BidLedger bids,
            EscrowLedger escrow,
            Mailbox mailbox,
            Currencies currencies,
            HouseLock lock,
            HouseRules rules,
            Approvals asked,
            Whispers told) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.bids = Objects.requireNonNull(bids, "bids");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.asked = Objects.requireNonNull(asked, "asked");
        this.told = Objects.requireNonNull(told, "told");
    }

    public sealed interface Outcome {

        record Leading(Bid bid, Optional<Bid> beaten, Instant endsAt) implements Outcome {}

        record Outbid(Money leading) implements Outcome {}

        record Gone() implements Outcome {}

        record Refused() implements Outcome {}

        record NotAnAuction() implements Outcome {}

        record TooLate() implements Outcome {}

        record YourOwn() implements Outcome {}

        record AlreadyWinning(Money yours) implements Outcome {}

        record WrongCurrency(CurrencyId wanted) implements Outcome {}

        record CurrencyNotReady(CurrencyId currency) implements Outcome {}

        record PriceNotWhole(Money offer) implements Outcome {}

        record TooLow(Money least) implements Outcome {}

        record CannotAfford(Money offer, Money balance) implements Outcome {}

        record PaymentFailed() implements Outcome {}
    }

    public Outcome run(ListingId id, UUID bidder, String bidderName, Money offer, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(bidder, "bidder");
        Objects.requireNonNull(bidderName, "bidderName");
        Objects.requireNonNull(offer, "offer");
        Objects.requireNonNull(now, "now");

        if (lock.isLocked()) {
            return new Outcome.Gone();
        }
        Optional<Listing> found = listings.byId(id).filter(listing -> listing.state() == ListingState.ACTIVE);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        Listing listing = found.get();
        if (listing.kind() != ListingKind.BIDDING) {
            return new Outcome.NotAnAuction();
        }
        if (!listing.expiresAt().isAfter(now)) {
            return new Outcome.TooLate();
        }
        if (listing.seller() instanceof Seller.Player owner
                && owner.id().equals(bidder)
                && !rules.allowsBuyingYourOwn()) {
            return new Outcome.YourOwn();
        }
        CurrencyId wanted = listing.unitPrice().currency();
        if (!offer.currency().equals(wanted)) {
            return new Outcome.WrongCurrency(wanted);
        }
        Optional<Currency> ready = currencies.byId(wanted);
        if (ready.isEmpty()) {
            return new Outcome.CurrencyNotReady(wanted);
        }
        Currency currency = ready.get();
        if (currency.isWhole() && hasAFraction(offer)) {
            return new Outcome.PriceNotWhole(offer);
        }

        Money step = rules.bidStep(wanted);
        Optional<Bid> leader = bids.leaderOf(id);
        if (leader.isPresent() && leader.get().bidder().equals(bidder)) {
            return new Outcome.AlreadyWinning(leader.get().amount());
        }
        Money least = leader.map(bid -> bid.amount().plus(step)).orElse(listing.unitPrice());
        if (!offer.isAtLeast(least)) {
            return new Outcome.TooLow(least);
        }
        Money balance = currency.balanceOf(bidder);
        if (!balance.isAtLeast(offer)) {
            return new Outcome.CannotAfford(offer, balance);
        }

        if (!asked.mayBid(bidder, bidderName, listing, offer)) {
            return new Outcome.Refused();
        }

        if (!currency.take(bidder, offer)) {
            return new Outcome.PaymentFailed();
        }
        Escrow held = escrow.hold(bidder, offer, EscrowPurpose.BID, id.toString(), now);
        Bid bid = new Bid(BidId.random(), id, bidder, bidderName, offer, held.id(), BidState.LEADING, now);

        BidLedger.Placed placed = bids.place(bid, step);
        if (placed instanceof BidLedger.Placed.Outbid outbid) {
            giveBack(bid, currency, now);
            return new Outcome.Outbid(outbid.leader().amount());
        }
        Optional<Bid> beaten = ((BidLedger.Placed.Taken) placed).beaten();
        beaten.ifPresent(loser -> giveBack(loser, currency, now));
        beaten.ifPresent(before -> told.beaten(before.bidder(), bid.amount()));
        return new Outcome.Leading(bid, beaten, extendIfItIsNearTheEnd(listing, now));
    }

    private Instant extendIfItIsNearTheEnd(Listing listing, Instant now) {
        Duration window = rules.antiSnipeWindow();
        Duration more = rules.antiSnipeExtension();
        if (window.isZero() || window.isNegative() || more.isZero() || more.isNegative()) {
            return listing.expiresAt();
        }
        if (Duration.between(now, listing.expiresAt()).compareTo(window) > 0) {
            return listing.expiresAt();
        }
        Instant until = now.plus(more);
        return listings.extendTo(listing.id(), until) ? until : listing.expiresAt();
    }

    private void giveBack(Bid bid, Currency currency, Instant now) {
        if (!escrow.release(bid.escrow(), now)) {
            return;
        }
        if (!currency.paysOffline() || !currency.give(bid.bidder(), bid.amount())) {
            mailbox.putMoney(bid.bidder(), bid.amount(), MailboxReason.BID_REFUND, now);
        }
    }

    private static boolean hasAFraction(Money money) {
        return money.amount().stripTrailingZeros().scale() > 0;
    }
}
