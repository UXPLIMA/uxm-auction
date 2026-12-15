package com.uxplima.auction.domain;

public enum BidState {
    LEADING,

    REFUNDED,

    WON;

    public boolean isTerminal() {
        return this != LEADING;
    }

    public boolean canMoveTo(BidState next) {
        if (next == null || next == LEADING) {
            return false;
        }
        return this == LEADING;
    }
}
