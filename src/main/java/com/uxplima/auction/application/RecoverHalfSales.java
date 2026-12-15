package com.uxplima.auction.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.SaleLedger;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.Sale;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.condition.currency.Money;

public final class RecoverHalfSales {

    private final SaleLedger sales;
    private final ListingRepository listings;
    private final Payout payout;
    private final HouseRules rules;

    public RecoverHalfSales(SaleLedger sales, ListingRepository listings, Payout payout, HouseRules rules) {
        this.sales = Objects.requireNonNull(sales, "sales");
        this.listings = Objects.requireNonNull(listings, "listings");
        this.payout = Objects.requireNonNull(payout, "payout");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public record Recovered(int finished, int undone) {}

    public Recovered run(Instant now) {
        Objects.requireNonNull(now, "now");
        List<SaleLedger.HalfSale> half = sales.halfSales(now.minus(rules.reconciliationWindow()));
        int finished = 0;
        int undone = 0;
        for (SaleLedger.HalfSale one : half) {
            if (!one.buyerPaid()) {
                sales.revert(one.sale(), now);
                undone++;
                continue;
            }
            if (!one.sellerPaid()) {
                payTheSeller(one.sale(), now);
                sales.markSellerPaid(one.sale(), now);
            }
            sales.settle(one.sale(), now);
            finished++;
        }
        return new Recovered(finished, undone);
    }

    private void payTheSeller(Sale sale, Instant now) {
        Optional<Listing> listing = listings.byId(sale.listing());
        if (listing.isEmpty() || !(listing.get().seller() instanceof Seller.Player seller)) {
            return;
        }
        Money price = listing.get().unitPrice().times(sale.units());
        payout.intoMailbox(seller.id(), price, now);
    }
}
