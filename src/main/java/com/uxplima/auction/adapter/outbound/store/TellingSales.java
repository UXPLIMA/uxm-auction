package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.application.port.SaleLedger;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.Sale;
import com.uxplima.uxmlib.condition.currency.Money;

public final class TellingSales implements SaleLedger {

    private final SaleLedger sales;
    private final ListingRepository listings;
    private final Notices notices;

    public TellingSales(SaleLedger sales, ListingRepository listings, Notices notices) {
        this.sales = Objects.requireNonNull(sales, "sales");
        this.listings = Objects.requireNonNull(listings, "listings");
        this.notices = Objects.requireNonNull(notices, "notices");
    }

    @Override
    public Claim claim(ListingId listing, int units, UUID buyer, String buyerName, Money total, Instant now) {
        return sales.claim(listing, units, buyer, buyerName, total, now);
    }

    @Override
    public void settle(Sale sale, Instant now) {
        sales.settle(sale, now);
        listings.byId(sale.listing())
                .ifPresent(listing -> notices.sold(listing, sale.units(), sale.total(), sale.buyerName()));
    }

    @Override
    public void revert(Sale sale, Instant now) {
        sales.revert(sale, now);
    }

    @Override
    public void markPaid(Sale sale, Instant now) {
        sales.markPaid(sale, now);
    }

    @Override
    public void markSellerPaid(Sale sale, Instant now) {
        sales.markSellerPaid(sale, now);
    }

    @Override
    public List<HalfSale> halfSales(Instant olderThan) {
        return sales.halfSales(olderThan);
    }
}
