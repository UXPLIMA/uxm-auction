package com.uxplima.auction.adapter.inbound.answer;

import java.util.Objects;

public enum Moment {
    LISTED("listed"),

    LISTED_AND_SOLD("listed-and-sold"),

    BOUGHT("bought"),

    BID_LEADING("bid-leading"),

    BID_OUTBID("bid-outbid"),

    BID_BEATEN("bid-beaten"),

    AUCTION_SOLD("auction-sold"),

    AUCTION_WON("auction-won"),

    MAILBOX_TOOK("mailbox-took");

    private final String id;

    Moment(String id) {
        this.id = id;
    }

    public String id() {
        Objects.requireNonNull(id, "id");
        return id;
    }
}
