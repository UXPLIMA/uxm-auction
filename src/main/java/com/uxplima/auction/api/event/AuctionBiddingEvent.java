package com.uxplima.auction.api.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.Money;

public final class AuctionBiddingEvent extends AuctionAskEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID bidder;
    private final String bidderName;
    private final Listing listing;
    private final Money offer;

    public AuctionBiddingEvent(UUID bidder, String bidderName, Listing listing, Money offer) {
        this.bidder = Objects.requireNonNull(bidder, "bidder");
        this.bidderName = Objects.requireNonNull(bidderName, "bidderName");
        this.listing = Objects.requireNonNull(listing, "listing");
        this.offer = Objects.requireNonNull(offer, "offer");
    }

    public UUID bidder() {
        return bidder;
    }

    public String bidderName() {
        return bidderName;
    }

    public Listing listing() {
        return listing;
    }

    public Money offer() {
        return offer;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}
