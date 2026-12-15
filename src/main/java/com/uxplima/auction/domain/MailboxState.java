package com.uxplima.auction.domain;

public enum MailboxState {
    PENDING,

    WAITING,

    CLAIMED,

    VOID;

    public boolean isTerminal() {
        return this == CLAIMED || this == VOID;
    }

    public boolean isVisible() {
        return this == WAITING;
    }

    public boolean canMoveTo(MailboxState next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> next == WAITING || next == VOID;
            case WAITING -> next == CLAIMED;
            case CLAIMED, VOID -> false;
        };
    }
}
