package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;

public interface ListingCloser {

    sealed interface Closed {

        record Taken(Listing listing, int returned, Optional<MailboxId> mailbox) implements Closed {}

        record Gone() implements Closed {}
    }

    Closed close(ListingId id, ListingState into, MailboxReason reason, String by, Instant now);

    List<Listing> expiredAt(Instant now, int limit);
}
