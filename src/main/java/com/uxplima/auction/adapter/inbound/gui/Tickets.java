package com.uxplima.auction.adapter.inbound.gui;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Tickets {

    private final Map<UUID, Ticket> held = new ConcurrentHashMap<>();

    public Optional<Ticket> of(UUID viewer) {
        return Optional.ofNullable(held.get(Objects.requireNonNull(viewer, "viewer")));
    }

    public void put(UUID viewer, Ticket ticket) {
        held.put(Objects.requireNonNull(viewer, "viewer"), Objects.requireNonNull(ticket, "ticket"));
    }

    public void forget(UUID viewer) {
        held.remove(Objects.requireNonNull(viewer, "viewer"));
    }
}
