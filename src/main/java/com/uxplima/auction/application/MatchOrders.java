package com.uxplima.auction.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.application.port.SaleLedger;
import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.Sale;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.Money;

public final class MatchOrders {

    private final OrderBook orders;
    private final SaleLedger sales;
    private final EscrowLedger escrow;
    private final Payout payout;
    private final Currencies currencies;
    private final HouseRules rules;

    public MatchOrders(
            OrderBook orders,
            SaleLedger sales,
            EscrowLedger escrow,
            Payout payout,
            Currencies currencies,
            HouseRules rules) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.sales = Objects.requireNonNull(sales, "sales");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.payout = Objects.requireNonNull(payout, "payout");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public record Filled(BuyOrder order, int units, Money paid, Money earned) {}

    public List<Filled> run(Listing listing, Instant now) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(now, "now");

        List<Filled> filled = new ArrayList<>();
        if (!(listing.seller() instanceof Seller.Player seller)) {
            return List.of();
        }
        Optional<Currency> currency = currencies.byId(listing.unitPrice().currency());
        if (currency.isEmpty()) {
            return List.of();
        }
        int left = listing.remaining();
        for (BuyOrder candidate : orders.matching(listing.item(), listing.unitPrice(), rules.autoFillCandidates())) {
            if (left < 1) {
                break;
            }
            if (!candidate.autoFill() || !candidate.matches(listing.item(), listing.unitPrice())) {
                continue;
            }
            if (candidate.buyer().equals(seller.id()) && !rules.allowsBuyingYourOwn()) {
                continue;
            }
            int units = Math.min(left, candidate.remaining());
            if (!listing.retail() && units < left) {
                continue;
            }
            Optional<Filled> one = fill(listing, candidate, units, seller.id(), now);
            if (one.isPresent()) {
                filled.add(one.get());
                left -= units;
            }
        }
        return List.copyOf(filled);
    }

    private Optional<Filled> fill(Listing listing, BuyOrder order, int units, UUID seller, Instant now) {
        Money price = order.unitPrice().times(units);
        SaleLedger.Claim claim = sales.claim(listing.id(), units, order.buyer(), order.buyerName(), price, now);
        if (!(claim instanceof SaleLedger.Claim.Taken taken)) {
            return Optional.empty();
        }
        Sale sale = taken.sale();

        if (!(orders.take(order.id(), units, now) instanceof OrderBook.Filled.Taken)) {
            sales.revert(sale, now);
            return Optional.empty();
        }
        Optional<EscrowId> row = orders.escrowOf(order.id());
        EscrowLedger.Paid paid =
                row.isEmpty() ? new EscrowLedger.Paid.Gone() : escrow.payPart(row.get(), seller, price, now);
        if (paid instanceof EscrowLedger.Paid.Gone) {
            sales.revert(sale, now);
            return Optional.empty();
        }
        if (paid instanceof EscrowLedger.Paid.Part rest) {
            orders.moveEscrow(order.id(), rest.rest().id());
        }

        Money earned = payout.toSeller(seller, price, listing.id().toString(), now);
        sales.settle(sale, now);
        return Optional.of(new Filled(order, units, price, earned));
    }
}
