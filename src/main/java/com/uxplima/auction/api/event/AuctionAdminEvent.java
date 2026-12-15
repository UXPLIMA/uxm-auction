package com.uxplima.auction.api.event;

import java.util.Objects;

import org.bukkit.event.HandlerList;

public final class AuctionAdminEvent extends AuctionEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String who;
    private final String move;
    private final String about;

    public AuctionAdminEvent(String who, String move, String about) {
        this.who = Objects.requireNonNull(who, "who");
        this.move = Objects.requireNonNull(move, "move");
        this.about = Objects.requireNonNull(about, "about");
    }

    public String who() {
        return who;
    }

    public String move() {
        return move;
    }

    public String about() {
        return about;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }
}
