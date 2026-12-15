package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.CategoryId;
import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.uxmlib.condition.currency.Money;
import org.jspecify.annotations.Nullable;

public interface HouseFacts {

    record Numbers(int listings, int auctions, int orders, int mailbox, int escrow, int halfSales) {}

    record About(
            Listing listing,
            @Nullable String closedBy,
            @Nullable Instant closedAt,
            List<Bid> bids,
            List<Escrow> held) {

        public About {
            Objects.requireNonNull(listing, "listing");
            bids = List.copyOf(bids);
            held = List.copyOf(held);
        }
    }

    record Mine(int listings, int bids, int orders, int mailbox) {}

    Numbers numbers();

    Mine mine(UUID player);

    int inCategory(CategoryId category);

    Optional<Money> topPrice(String material);

    Optional<About> about(ListingId id);
}
