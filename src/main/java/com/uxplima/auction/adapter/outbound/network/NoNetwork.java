package com.uxplima.auction.adapter.outbound.network;

import java.util.function.Consumer;

import com.uxplima.auction.application.port.HouseBus;

public final class NoNetwork implements HouseBus {

    @Override
    public void publish(Message message) {}

    @Override
    public void subscribe(Consumer<Message> listener) {}

    @Override
    public void close() {}
}
