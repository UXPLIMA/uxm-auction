package com.uxplima.auction.domain;

public enum ListingState {
    ACTIVE,

    SOLD,

    EXPIRED,

    CANCELLED,

    REMOVED;

    public boolean isTerminal() {
        return this != ACTIVE;
    }

    public boolean canMoveTo(ListingState next) {
        if (next == null || next == ACTIVE) {
            return false;
        }
        return this == ACTIVE;
    }
}
