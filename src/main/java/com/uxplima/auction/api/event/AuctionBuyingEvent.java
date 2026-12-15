package com.uxplima.auction.api.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.auction.domain.Listing;

public final class AuctionBuyingEvent extends AuctionAskEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID buyer;
    private final String buyerName;
    private final Listing listing;
    private final int units;

    public AuctionBuyingEvent(UUID buyer, String buyerName, Listing listing, int units) {
        this.buyer = Objects.requireNonNull(buyer, "buyer");
        this.buyerName = Objects.requireNonNull(buyerName, "buyerName");
        this.listing = Objects.requireNonNull(listing, "listing");
        this.units = units;
    }

    public UUID buyer() {
        return buyer;
    }

    public String buyerName() {
        return buyerName;
    }

    public Listing listing() {
        return listing;
    }

    public int units() {
        return units;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}
