package com.uxplima.auction.application.port;

import java.time.Instant;

public interface Housekeeping {

    record Deleted(int listings, int bids, int orders, int mailbox, int sales, int escrow) {

        public int total() {
            return listings + bids + orders + mailbox + sales + escrow;
        }
    }

    Deleted purge(Instant before);
}
