package com.uxplima.auction.application;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.auction.application.port.Approvals;
import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.HeldItem;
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

public final class CreateListing {

    private final ListingRepository listings;
    private final Mailbox mailbox;
    private final Currencies currencies;
    private final HouseLock lock;
    private final HouseRules rules;
    private final FeeSchedule fees;
    private final Book book;
    private final Approvals asked;

    public CreateListing(
            ListingRepository listings,
            Mailbox mailbox,
            Currencies currencies,
            HouseLock lock,
            HouseRules rules,
            FeeSchedule fees,
            Book book,
            Approvals asked) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.fees = Objects.requireNonNull(fees, "fees");
        this.book = Objects.requireNonNull(book, "book");
        this.asked = Objects.requireNonNull(asked, "asked");
    }

    @FunctionalInterface
    public interface Book {

        List<MatchOrders.Filled> offer(Listing listing, Instant now);

        static Book closed() {
            return (listing, now) -> List.of();
        }
    }

    public record Request(
            Seller.Player seller, ListingKind kind, Money unitPrice, int units, boolean retail, Duration duration) {

        public Request {
            Objects.requireNonNull(seller, "seller");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(unitPrice, "unitPrice");
            Objects.requireNonNull(duration, "duration");
        }
    }

    public sealed interface Outcome {

        record Listed(Listing listing, Money fee, int soldAtOnce, Money earned) implements Outcome {}

        record HouseIsLocked() implements Outcome {}

        record NothingToSell() implements Outcome {}

        record NotThatMany(int held) implements Outcome {}

        record TooManyListings(int limit) implements Outcome {}

        record CurrencyNotReady(CurrencyId currency) implements Outcome {}

        record PriceNotWhole(Money price) implements Outcome {}

        record PriceTooLow(Money minimum) implements Outcome {}

        record PriceTooHigh(Money maximum) implements Outcome {}

        record BadDuration(Duration limit) implements Outcome {}

        record RetailNotAllowed() implements Outcome {}

        record CannotAffordTheFee(Money fee, Money balance) implements Outcome {}

        record ItemGone() implements Outcome {}

        record Refused() implements Outcome {}

        record NotListed(String reason) implements Outcome {}
    }

    public Outcome run(Request request, HeldItem held, Instant now) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(now, "now");

        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }
        UUID seller = request.seller().id();
        Optional<Currency> ready = currencies.byId(request.unitPrice().currency());
        if (ready.isEmpty()) {
            return new Outcome.CurrencyNotReady(request.unitPrice().currency());
        }
        Currency currency = ready.get();

        Optional<Outcome> refused = check(request, held, currency);
        if (refused.isPresent()) {
            return refused.get();
        }

        if (!asked.mayList(
                seller,
                request.seller().name(),
                held.describe(),
                request.kind(),
                request.unitPrice(),
                request.units())) {
            return new Outcome.Refused();
        }

        Money fee = fees.listingFee(seller, request.unitPrice().times(request.units()));
        if (fee.isPositive() && !currency.balanceOf(seller).isAtLeast(fee)) {
            return new Outcome.CannotAffordTheFee(fee, currency.balanceOf(seller));
        }

        Optional<byte[]> taken = held.take(request.units());
        if (taken.isEmpty()) {
            return new Outcome.ItemGone();
        }
        byte[] itemData = taken.get();

        if (fee.isPositive() && !currency.take(seller, fee)) {
            giveItemBack(seller, itemData, request.units(), now);
            return new Outcome.CannotAffordTheFee(fee, currency.balanceOf(seller));
        }

        Listing listing = new Listing(
                ListingId.random(),
                request.kind(),
                request.seller(),
                held.describe(),
                request.unitPrice(),
                request.units(),
                request.units(),
                request.retail(),
                ListingState.ACTIVE,
                now,
                now.plus(request.duration()));
        try {
            listings.insert(listing, itemData);
        } catch (RuntimeException failure) {
            giveItemBack(seller, itemData, request.units(), now);
            giveMoneyBack(seller, fee, currency, now);
            return new Outcome.NotListed(String.valueOf(failure.getMessage()));
        }

        int soldAtOnce = 0;
        Money earned = Money.zero(request.unitPrice().currency());
        for (MatchOrders.Filled one : book.offer(listing, now)) {
            soldAtOnce += one.units();
            earned = earned.plus(one.earned());
        }
        return new Outcome.Listed(listing, fee, soldAtOnce, earned);
    }

    private Optional<Outcome> check(Request request, HeldItem held, Currency currency) {
        if (held.amount() < 1 || request.units() < 1) {
            return Optional.of(new Outcome.NothingToSell());
        }
        if (request.units() > held.amount()) {
            return Optional.of(new Outcome.NotThatMany(held.amount()));
        }
        if (request.retail() && (!rules.allowsRetail() || request.kind() == ListingKind.BIDDING)) {
            return Optional.of(new Outcome.RetailNotAllowed());
        }
        Money price = request.unitPrice();
        if (!price.isPositive()) {
            return Optional.of(
                    new Outcome.PriceTooLow(rules.minimumPrice(price.currency()).orElse(price)));
        }
        if (currency.isWhole() && hasAFraction(price)) {
            return Optional.of(new Outcome.PriceNotWhole(price));
        }
        Optional<Money> least = rules.minimumPrice(price.currency());
        if (least.isPresent() && !price.isAtLeast(least.get())) {
            return Optional.of(new Outcome.PriceTooLow(least.get()));
        }
        Optional<Money> most = rules.maximumPrice(price.currency());
        if (most.isPresent() && price.isMoreThan(most.get())) {
            return Optional.of(new Outcome.PriceTooHigh(most.get()));
        }
        Duration limit = rules.maximumDuration();
        Duration asked = request.duration();
        if (asked.isZero() || asked.isNegative() || asked.compareTo(limit) > 0) {
            return Optional.of(new Outcome.BadDuration(limit));
        }
        OptionalInt allowed = rules.maxListingsPerSeller();
        if (allowed.isPresent() && listings.countActiveOf(request.seller().id()) >= allowed.getAsInt()) {
            return Optional.of(new Outcome.TooManyListings(allowed.getAsInt()));
        }
        return Optional.empty();
    }

    private void giveItemBack(UUID seller, byte[] itemData, int units, Instant now) {
        mailbox.putItem(seller, itemData, units, MailboxReason.LISTING_FAILED, now);
    }

    private void giveMoneyBack(UUID seller, Money fee, Currency currency, Instant now) {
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
