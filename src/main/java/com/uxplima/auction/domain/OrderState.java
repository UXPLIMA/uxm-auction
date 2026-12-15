package com.uxplima.auction.domain;

public enum OrderState {
    OPEN,

    FILLED,

    EXPIRED,

    CANCELLED,

    REMOVED;

    public boolean isTerminal() {
        return this != OPEN;
    }

    public boolean canMoveTo(OrderState next) {
        if (next == null || next == OPEN) {
            return false;
        }
        return this == OPEN;
    }
}
