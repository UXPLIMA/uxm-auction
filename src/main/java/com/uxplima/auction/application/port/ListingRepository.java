package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.uxmlib.condition.currency.Money;

public interface ListingRepository {

    void insert(Listing listing, byte[] itemData);

    Optional<Listing> byId(ListingId id);

    Optional<byte[]> itemDataOf(ListingId id);

    Map<ListingId, byte[]> itemDataOf(Collection<ListingId> ids);

    List<Listing> activeOf(UUID seller);

    int countActiveOf(UUID seller);

    boolean repriceTo(ListingId id, Money unitPrice);

    boolean extendTo(ListingId id, Instant until);
}
