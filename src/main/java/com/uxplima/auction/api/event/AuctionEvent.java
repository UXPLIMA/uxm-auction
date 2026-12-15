package com.uxplima.auction.api.event;

import org.bukkit.event.Event;

public abstract class AuctionEvent extends Event {

    protected AuctionEvent() {
        super(false);
    }
}
