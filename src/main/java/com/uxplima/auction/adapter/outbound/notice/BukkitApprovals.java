package com.uxplima.auction.adapter.outbound.notice;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;

import com.uxplima.auction.api.event.AuctionBiddingEvent;
import com.uxplima.auction.api.event.AuctionBuyingEvent;
import com.uxplima.auction.api.event.AuctionListingEvent;
import com.uxplima.auction.application.port.Approvals;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.uxmlib.condition.currency.Money;

public final class BukkitApprovals implements Approvals {

    @FunctionalInterface
    public interface Ask {

        boolean call(Event event);
    }

    @FunctionalInterface
    public interface OnATick {

        Optional<Boolean> ask(Supplier<Boolean> question);
    }

    private final Ask ask;
    private final OnATick tick;

    public BukkitApprovals(Ask ask, OnATick tick) {
        this.ask = Objects.requireNonNull(ask, "ask");
        this.tick = Objects.requireNonNull(tick, "tick");
    }

    public static Ask ofServer() {
        return event -> {
            org.bukkit.Bukkit.getPluginManager().callEvent(event);
            return !(event instanceof Cancellable cancellable) || !cancellable.isCancelled();
        };
    }

    @Override
    public boolean mayList(
            UUID seller, String sellerName, ListedItem item, ListingKind kind, Money unitPrice, int units) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(item, "item");
        return allowed(() -> new AuctionListingEvent(seller, sellerName, item, kind, unitPrice, units));
    }

    @Override
    public boolean mayBuy(UUID buyer, String buyerName, Listing listing, int units) {
        Objects.requireNonNull(buyer, "buyer");
        Objects.requireNonNull(listing, "listing");
        return allowed(() -> new AuctionBuyingEvent(buyer, buyerName, listing, units));
    }

    @Override
    public boolean mayBid(UUID bidder, String bidderName, Listing listing, Money offer) {
        Objects.requireNonNull(bidder, "bidder");
        Objects.requireNonNull(listing, "listing");
        return allowed(() -> new AuctionBiddingEvent(bidder, bidderName, listing, offer));
    }

    private boolean allowed(Supplier<Event> question) {
        return tick.ask(() -> ask.call(question.get())).orElse(true);
    }
}
