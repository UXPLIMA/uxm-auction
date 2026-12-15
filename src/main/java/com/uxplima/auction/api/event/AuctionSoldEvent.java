package com.uxplima.auction.api.event;

import java.util.Objects;

import org.bukkit.event.HandlerList;

import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.Money;

public final class AuctionSoldEvent extends AuctionEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Listing listing;
    private final int units;
    private final Money total;
    private final String buyerName;

    public AuctionSoldEvent(Listing listing, int units, Money total, String buyerName) {
        this.listing = Objects.requireNonNull(listing, "listing");
        this.total = Objects.requireNonNull(total, "total");
        this.buyerName = Objects.requireNonNull(buyerName, "buyerName");
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least 1, got: " + units);
        }
        this.units = units;
    }

    public Listing listing() {
        return listing;
    }

    public int units() {
        return units;
    }

    public Money total() {
        return total;
    }

    public String buyerName() {
        return buyerName;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}
