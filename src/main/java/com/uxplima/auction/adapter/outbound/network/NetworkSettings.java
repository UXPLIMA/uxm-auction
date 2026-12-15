package com.uxplima.auction.adapter.outbound.network;

import java.time.Duration;
import java.util.Objects;

public record NetworkSettings(Transport transport, String serverId, Duration pollEvery, Duration keepFor, Redis redis) {

    public enum Transport {
        NONE,

        SQL,

        REDIS
    }

    public record Redis(
            String host, int port, String user, String password, int database, boolean ssl, String channel) {

        public Redis {
            Objects.requireNonNull(host, "host");
            Objects.requireNonNull(user, "user");
            Objects.requireNonNull(password, "password");
            Objects.requireNonNull(channel, "channel");
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("network.redis.port must be a port number");
            }
            if (database < 0) {
                throw new IllegalArgumentException("network.redis.database must not be negative");
            }
            if (channel.isBlank()) {
                throw new IllegalArgumentException("network.redis.channel must not be empty");
            }
        }

        public static Redis none() {
            return new Redis("127.0.0.1", 6379, "", "", 0, false, "uxmauction");
        }
    }

    public NetworkSettings {
        Objects.requireNonNull(transport, "transport");
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(pollEvery, "pollEvery");
        Objects.requireNonNull(keepFor, "keepFor");
        Objects.requireNonNull(redis, "redis");
        if (serverId.isBlank()) {
            throw new IllegalArgumentException("a server id must not be empty");
        }
        if (pollEvery.isNegative() || pollEvery.isZero()) {
            throw new IllegalArgumentException("network.poll-every must be longer than nothing");
        }
        if (keepFor.compareTo(pollEvery) < 0) {
            throw new IllegalArgumentException("network.keep-for must be at least as long as network.poll-every");
        }
    }

    public static NetworkSettings alone() {
        return new NetworkSettings(Transport.NONE, "alone", Duration.ofSeconds(1), Duration.ofMinutes(5), Redis.none());
    }
}
