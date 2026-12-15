package com.uxplima.auction.adapter.outbound.notice;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;

import com.uxplima.auction.api.event.AuctionAdminEvent;
import com.uxplima.auction.api.event.AuctionListedEvent;
import com.uxplima.auction.api.event.AuctionSoldEvent;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.Money;

public final class BukkitNotices implements Notices {

    @FunctionalInterface
    public interface Fire {
        void call(Event event);
    }

    @FunctionalInterface
    public interface OnATick {
        void run(Runnable work);
    }

    private final Fire fire;
    private final OnATick tick;

    public BukkitNotices(Fire fire, OnATick tick) {
        this.fire = Objects.requireNonNull(fire, "fire");
        this.tick = Objects.requireNonNull(tick, "tick");
    }

    public static Fire ofServer() {
        return event -> Bukkit.getPluginManager().callEvent(event);
    }

    @Override
    public void listed(Listing listing) {
        Objects.requireNonNull(listing, "listing");
        tick.run(() -> fire.call(new AuctionListedEvent(listing)));
    }

    @Override
    public void sold(Listing listing, int units, Money total, String buyer) {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(total, "total");
        Objects.requireNonNull(buyer, "buyer");
        tick.run(() -> fire.call(new AuctionSoldEvent(listing, units, total, buyer)));
    }

    @Override
    public void operator(String who, String move, String about) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(move, "move");
        Objects.requireNonNull(about, "about");
        tick.run(() -> fire.call(new AuctionAdminEvent(who, move, about)));
    }
}
