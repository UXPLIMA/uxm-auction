package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.Sale;
import com.uxplima.uxmlib.condition.currency.Money;

public interface SaleLedger {

    sealed interface Claim {

        record Taken(Sale sale) implements Claim {}

        record Gone() implements Claim {}

        record NotEnough(int left) implements Claim {}
    }

    Claim claim(ListingId listing, int units, UUID buyer, String buyerName, Money total, Instant now);

    void settle(Sale sale, Instant now);

    void revert(Sale sale, Instant now);

    record HalfSale(Sale sale, boolean buyerPaid, boolean sellerPaid) {}

    void markPaid(Sale sale, Instant now);

    void markSellerPaid(Sale sale, Instant now);

    List<HalfSale> halfSales(Instant olderThan);
}
