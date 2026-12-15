package com.uxplima.auction.adapter.outbound.network;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.HouseBus;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.OrderId;

final class Wire {

    private static final String LISTING = "listing";
    private static final String ORDER = "order";
    private static final String MAILBOX = "mailbox";
    private static final String LOCK = "lock";
    private static final String RELOAD = "reload";
    private static final String LOCKED = "locked:";
    private static final String OPEN = "open:";

    private Wire() {}

    static String kindOf(HouseBus.Message message) {
        return switch (message) {
            case HouseBus.Message.ListingChanged ignored -> LISTING;
            case HouseBus.Message.OrderChanged ignored -> ORDER;
            case HouseBus.Message.MailboxArrived ignored -> MAILBOX;
            case HouseBus.Message.HouseLocked ignored -> LOCK;
            case HouseBus.Message.FilesReloaded ignored -> RELOAD;
        };
    }

    static String bodyOf(HouseBus.Message message) {
        return switch (message) {
            case HouseBus.Message.ListingChanged listing -> listing.id().toString();
            case HouseBus.Message.OrderChanged order -> order.id().toString();
            case HouseBus.Message.MailboxArrived mailbox -> mailbox.owner().toString();
            case HouseBus.Message.HouseLocked lock -> (lock.locked() ? LOCKED : OPEN) + lock.by();
            case HouseBus.Message.FilesReloaded ignored -> "";
        };
    }

    static Optional<HouseBus.Message> read(String kind, String body) {
        return switch (kind) {
            case LISTING -> id(body).map(ListingId::new).map(HouseBus.Message.ListingChanged::new);
            case ORDER -> id(body).map(OrderId::new).map(HouseBus.Message.OrderChanged::new);
            case MAILBOX -> id(body).map(HouseBus.Message.MailboxArrived::new);
            case LOCK -> Optional.of(lock(body));
            case RELOAD -> Optional.of(new HouseBus.Message.FilesReloaded());
            default -> Optional.empty();
        };
    }

    private static HouseBus.Message lock(String body) {
        boolean locked = body.startsWith(LOCKED);
        String by = body.substring(locked ? LOCKED.length() : Math.min(OPEN.length(), body.length()));
        return new HouseBus.Message.HouseLocked(locked, by);
    }

    private static Optional<UUID> id(String body) {
        try {
            return Optional.of(UUID.fromString(body));
        } catch (IllegalArgumentException notAnId) {
            return Optional.empty();
        }
    }
}
