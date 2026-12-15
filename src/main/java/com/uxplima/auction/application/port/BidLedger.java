package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.BidId;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.uxmlib.condition.currency.Money;

public interface BidLedger {

    Optional<Bid> leaderOf(ListingId listing);

    List<Bid> of(ListingId listing);

    List<Bid> leadingOf(UUID bidder);

    sealed interface Placed {

        record Taken(Bid bid, Optional<Bid> beaten) implements Placed {}

        record Outbid(Bid leader) implements Placed {}
    }

    Placed place(Bid bid, Money step);

    sealed interface Ended {

        record Won(Bid bid, MailboxId delivery) implements Ended {}

        record Gone() implements Ended {}
    }

    Ended award(ListingId listing, BidId winner, String by, Instant now);

    Optional<Bid> refundLeader(ListingId listing, Instant now);
}
