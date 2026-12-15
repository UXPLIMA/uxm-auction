package com.uxplima.auction.adapter.outbound.network;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import com.uxplima.auction.application.port.HouseBus;
import com.uxplima.uxmlib.redis.RedisBus;

public final class RedisNetwork implements HouseBus {

    private static final char FIELD = '\0';

    private final RedisBus wire;
    private final String channel;
    private final String serverId;
    private final List<Consumer<Message>> listeners = new CopyOnWriteArrayList<>();

    public RedisNetwork(RedisBus wire, String channel, String serverId) {
        this.wire = Objects.requireNonNull(wire, "wire");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.serverId = Objects.requireNonNull(serverId, "serverId");
        wire.subscribe(channel, this::heard);
    }

    @Override
    public void publish(Message message) {
        Objects.requireNonNull(message, "message");
        String frame = serverId + FIELD + Wire.kindOf(message) + FIELD + Wire.bodyOf(message);
        wire.publish(channel, frame.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void subscribe(Consumer<Message> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    private void heard(byte[] frame) {
        String read = new String(frame, StandardCharsets.UTF_8);
        String[] fields = read.split(String.valueOf(FIELD), 3);
        if (fields.length < 3 || fields[0].equals(serverId)) {
            return;
        }
        Optional<Message> message = Wire.read(fields[1], fields[2]);
        message.ifPresent(one -> {
            for (Consumer<Message> listener : listeners) {
                listener.accept(one);
            }
        });
    }

    @Override
    public void close() {
        listeners.clear();
        wire.close();
    }
}
