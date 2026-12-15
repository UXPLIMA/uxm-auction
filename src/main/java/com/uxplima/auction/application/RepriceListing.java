package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Mailbox;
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

public final class RepriceListing {

    private final ListingRepository listings;
    private final Mailbox mailbox;
    private final Currencies currencies;
    private final HouseLock lock;
    private final HouseRules rules;
    private final FeeSchedule fees;

    public RepriceListing(
            ListingRepository listings,
            Mailbox mailbox,
            Currencies currencies,
            HouseLock lock,
            HouseRules rules,
            FeeSchedule fees) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.fees = Objects.requireNonNull(fees, "fees");
    }

    public sealed interface Outcome {

        record Repriced(Listing listing, Money was, Money now, Money fee) implements Outcome {}

        record Gone() implements Outcome {}

        record NotYours() implements Outcome {}

        record HouseIsLocked() implements Outcome {}

        record NotForSale() implements Outcome {}

        record WrongCurrency(CurrencyId wanted) implements Outcome {}

        record CurrencyNotReady(CurrencyId currency) implements Outcome {}

        record PriceNotWhole(Money price) implements Outcome {}

        record NotLower(Money asking) implements Outcome {}

        record PriceTooLow(Money minimum) implements Outcome {}

        record CannotAffordTheFee(Money fee, Money balance) implements Outcome {}
    }

    public Outcome run(ListingId id, UUID seller, Money unitPrice, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(unitPrice, "unitPrice");
        Objects.requireNonNull(now, "now");

        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }
        Optional<Listing> found = listings.byId(id).filter(listing -> listing.state() == ListingState.ACTIVE);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        Listing listing = found.get();
        if (!(listing.seller() instanceof Seller.Player owner) || !owner.id().equals(seller)) {
            return new Outcome.NotYours();
        }
        if (listing.kind() != ListingKind.FIXED_PRICE) {
            return new Outcome.NotForSale();
        }
        CurrencyId wanted = listing.unitPrice().currency();
        if (!unitPrice.currency().equals(wanted)) {
            return new Outcome.WrongCurrency(wanted);
        }
        Optional<Currency> ready = currencies.byId(wanted);
        if (ready.isEmpty()) {
            return new Outcome.CurrencyNotReady(wanted);
        }
        Currency currency = ready.get();
        if (currency.isWhole() && hasAFraction(unitPrice)) {
            return new Outcome.PriceNotWhole(unitPrice);
        }
        if (!listing.unitPrice().isMoreThan(unitPrice)) {
            return new Outcome.NotLower(listing.unitPrice());
        }
        Optional<Money> least = rules.minimumPrice(wanted);
        if (!unitPrice.isPositive() || (least.isPresent() && !unitPrice.isAtLeast(least.get()))) {
            return new Outcome.PriceTooLow(least.orElse(unitPrice));
        }

        Money fee = fees.repriceFee(seller, unitPrice.times(listing.remaining()));
        if (fee.isPositive() && !currency.balanceOf(seller).isAtLeast(fee)) {
            return new Outcome.CannotAffordTheFee(fee, currency.balanceOf(seller));
        }
        if (fee.isPositive() && !currency.take(seller, fee)) {
            return new Outcome.CannotAffordTheFee(fee, currency.balanceOf(seller));
        }
        if (!listings.repriceTo(id, unitPrice)) {
            giveTheFeeBack(seller, fee, currency, now);
            return new Outcome.Gone();
        }
        return new Outcome.Repriced(listing, listing.unitPrice(), unitPrice, fee);
    }

    private void giveTheFeeBack(UUID seller, Money fee, Currency currency, Instant now) {
        if (!fee.isPositive()) {
            return;
        }
        if (!currency.paysOffline() || !currency.give(seller, fee)) {
            mailbox.putMoney(seller, fee, MailboxReason.LISTING_FAILED, now);
        }
    }

    private static boolean hasAFraction(Money money) {
        return money.amount().stripTrailingZeros().scale() > 0;
    }
}
