package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.Approvals;
import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.SaleLedger;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.Sale;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class BuyListing {

    private final ListingRepository listings;
    private final SaleLedger ledger;
    private final Payout payout;
    private final Currencies currencies;
    private final FeeSchedule fees;
    private final HouseLock lock;
    private final HouseRules rules;
    private final Approvals asked;

    public BuyListing(
            ListingRepository listings,
            SaleLedger ledger,
            Payout payout,
            Currencies currencies,
            FeeSchedule fees,
            HouseLock lock,
            HouseRules rules,
            Approvals asked) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.payout = Objects.requireNonNull(payout, "payout");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.fees = Objects.requireNonNull(fees, "fees");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.asked = Objects.requireNonNull(asked, "asked");
    }

    public sealed interface Outcome {

        record Bought(Sale sale, Listing listing, Money paid, Money earned) implements Outcome {}

        record Gone() implements Outcome {}

        record Refused() implements Outcome {}

        record NotEnough(int left) implements Outcome {}

        record WholeLotOnly(int lot) implements Outcome {}

        record NotForSale() implements Outcome {}

        record YourOwn() implements Outcome {}

        record HouseIsLocked() implements Outcome {}

        record CurrencyNotReady(CurrencyId currency) implements Outcome {}

        record PriceNotWhole(Money price) implements Outcome {}

        record CannotAfford(Money price, Money balance) implements Outcome {}

        record PaymentFailed() implements Outcome {}
    }

    public Outcome run(UUID buyer, String buyerName, ListingId id, int wanted, Instant now) {
        Objects.requireNonNull(buyer, "buyer");
        Objects.requireNonNull(buyerName, "buyerName");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");

        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }

        Optional<Listing> found = listings.byId(id);
        if (found.isEmpty() || found.get().state() != ListingState.ACTIVE) {
            return new Outcome.Gone();
        }
        Listing listing = found.get();
        if (listing.kind() != ListingKind.FIXED_PRICE) {
            return new Outcome.NotForSale();
        }
        if (isTheirOwn(listing, buyer) && !rules.allowsBuyingYourOwn()) {
            return new Outcome.YourOwn();
        }

        int units = listing.purchasableUnits(wanted);
        if (units == 0) {
            return !listing.retail() && wanted < listing.remaining()
                    ? new Outcome.WholeLotOnly(listing.remaining())
                    : new Outcome.NotEnough(listing.remaining());
        }

        CurrencyId currencyId = listing.unitPrice().currency();
        Optional<Currency> ready = currencies.byId(currencyId);
        if (ready.isEmpty()) {
            return new Outcome.CurrencyNotReady(currencyId);
        }
        Currency currency = ready.get();

        Money price = listing.priceOf(units);
        Money total = price.plus(fees.purchaseTax(buyer, price));
        if (currency.isWhole() && hasAFraction(total)) {
            return new Outcome.PriceNotWhole(total);
        }

        Money balance = currency.balanceOf(buyer);
        if (!balance.isAtLeast(total)) {
            return new Outcome.CannotAfford(total, balance);
        }

        if (!asked.mayBuy(buyer, buyerName, listing, units)) {
            return new Outcome.Refused();
        }

        SaleLedger.Claim claim = ledger.claim(id, units, buyer, buyerName, total, now);
        if (claim instanceof SaleLedger.Claim.Gone) {
            return new Outcome.Gone();
        }
        if (claim instanceof SaleLedger.Claim.NotEnough shortOf) {
            return new Outcome.NotEnough(shortOf.left());
        }
        Sale sale = ((SaleLedger.Claim.Taken) claim).sale();

        if (!currency.take(buyer, total)) {
            ledger.revert(sale, now);
            return new Outcome.PaymentFailed();
        }
        ledger.markPaid(sale, now);

        Money earned = payTheSeller(listing, price, now);
        ledger.markSellerPaid(sale, now);
        ledger.settle(sale, now);
        return new Outcome.Bought(sale, listing, total, earned);
    }

    private Money payTheSeller(Listing listing, Money price, Instant now) {
        if (!(listing.seller() instanceof Seller.Player seller)) {
            return price;
        }
        return payout.toSeller(seller.id(), price, listing.id().toString(), now);
    }

    private static boolean isTheirOwn(Listing listing, UUID buyer) {
        return listing.seller() instanceof Seller.Player seller && seller.id().equals(buyer);
    }

    private static boolean hasAFraction(Money amount) {
        return amount.amount().stripTrailingZeros().scale() > 0;
    }
}
