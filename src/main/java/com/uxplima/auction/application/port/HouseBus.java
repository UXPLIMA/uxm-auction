package com.uxplima.auction.application.port;

import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.OrderId;

public interface HouseBus extends AutoCloseable {

    sealed interface Message {

        record ListingChanged(ListingId id) implements Message {}

        record OrderChanged(OrderId id) implements Message {}

        record MailboxArrived(UUID owner) implements Message {}

        record HouseLocked(boolean locked, String by) implements Message {}

        record FilesReloaded() implements Message {}
    }

    void publish(Message message);

    void subscribe(Consumer<Message> listener);

    @Override
    void close();
}
