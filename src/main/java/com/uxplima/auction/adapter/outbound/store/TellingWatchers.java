package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Watchlist;
import com.uxplima.auction.application.port.Whispers;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.Seller;
import com.uxplima.auction.domain.Watch;
import com.uxplima.uxmlib.condition.currency.Money;

public final class TellingWatchers implements ListingRepository {

    private final ListingRepository listings;
    private final Watchlist watches;
    private final Whispers told;
    private final HouseRules rules;

    public TellingWatchers(ListingRepository listings, Watchlist watches, Whispers told, HouseRules rules) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.watches = Objects.requireNonNull(watches, "watches");
        this.told = Objects.requireNonNull(told, "told");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public void insert(Listing listing, byte[] itemData) {
        listings.insert(listing, itemData);
        UUID seller = listing.seller() instanceof Seller.Player player ? player.id() : null;
        for (Watch watch : watches.waitingFor(listing.item().identity(), rules.watchesTold())) {
            if (!watch.owner().equals(seller)) {
                told.watched(watch.owner(), listing);
            }
        }
    }

    @Override
    public Optional<Listing> byId(ListingId id) {
        return listings.byId(id);
    }

    @Override
    public Optional<byte[]> itemDataOf(ListingId id) {
        return listings.itemDataOf(id);
    }

    @Override
    public Map<ListingId, byte[]> itemDataOf(Collection<ListingId> ids) {
        return listings.itemDataOf(ids);
    }

    @Override
    public List<Listing> activeOf(UUID seller) {
        return listings.activeOf(seller);
    }

    @Override
    public int countActiveOf(UUID seller) {
        return listings.countActiveOf(seller);
    }

    @Override
    public boolean repriceTo(ListingId id, Money unitPrice) {
        return listings.repriceTo(id, unitPrice);
    }

    @Override
    public boolean extendTo(ListingId id, Instant until) {
        return listings.extendTo(id, until);
    }
}
