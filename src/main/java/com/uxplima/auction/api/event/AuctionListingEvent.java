package com.uxplima.auction.api.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.uxmlib.condition.currency.Money;

public final class AuctionListingEvent extends AuctionAskEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID seller;
    private final String sellerName;
    private final ListedItem item;
    private final ListingKind kind;
    private final Money unitPrice;
    private final int units;

    public AuctionListingEvent(
            UUID seller, String sellerName, ListedItem item, ListingKind kind, Money unitPrice, int units) {
        this.seller = Objects.requireNonNull(seller, "seller");
        this.sellerName = Objects.requireNonNull(sellerName, "sellerName");
        this.item = Objects.requireNonNull(item, "item");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.unitPrice = Objects.requireNonNull(unitPrice, "unitPrice");
        this.units = units;
    }

    public UUID seller() {
        return seller;
    }

    public String sellerName() {
        return sellerName;
    }

    public ListedItem item() {
        return item;
    }

    public ListingKind kind() {
        return kind;
    }

    public Money unitPrice() {
        return unitPrice;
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
