package com.uxplima.auction.application.port;

import java.util.UUID;

import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.uxmlib.condition.currency.Money;

public interface Approvals {

    boolean mayList(UUID seller, String sellerName, ListedItem item, ListingKind kind, Money unitPrice, int units);

    boolean mayBuy(UUID buyer, String buyerName, Listing listing, int units);

    boolean mayBid(UUID bidder, String bidderName, Listing listing, Money offer);

    static Approvals everything() {
        return new Approvals() {

            @Override
            public boolean mayList(
                    UUID seller, String sellerName, ListedItem item, ListingKind kind, Money unitPrice, int units) {
                return true;
            }

            @Override
            public boolean mayBuy(UUID buyer, String buyerName, Listing listing, int units) {
                return true;
            }

            @Override
            public boolean mayBid(UUID bidder, String bidderName, Listing listing, Money offer) {
                return true;
            }
        };
    }
}
