package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class TellingListings implements ListingRepository {

    private final ListingRepository listings;
    private final Notices notices;

    public TellingListings(ListingRepository listings, Notices notices) {
        this.listings = Objects.requireNonNull(listings, "listings");
        this.notices = Objects.requireNonNull(notices, "notices");
    }

    @Override
    public void insert(Listing listing, byte[] itemData) {
        listings.insert(listing, itemData);
        notices.listed(listing);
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
