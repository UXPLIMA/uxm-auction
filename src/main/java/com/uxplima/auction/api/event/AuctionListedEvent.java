package com.uxplima.auction.api.event;

import java.util.Objects;

import org.bukkit.event.HandlerList;

import com.uxplima.auction.domain.Listing;

public final class AuctionListedEvent extends AuctionEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Listing listing;

    public AuctionListedEvent(Listing listing) {
        this.listing = Objects.requireNonNull(listing, "listing");
    }

    public Listing listing() {
        return listing;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}
