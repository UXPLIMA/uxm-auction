package com.uxplima.auction.domain;

public enum EscrowState {
    HELD,

    RELEASED,

    PAID;

    public boolean isTerminal() {
        return this != HELD;
    }

    public boolean canMoveTo(EscrowState next) {
        if (next == null || next == HELD) {
            return false;
        }
        return this == HELD;
    }
}
