package com.uxplima.auction.adapter.outbound.config;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.auction.adapter.outbound.network.NetworkSettings;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.config.HoconConfig;

public final class ConfiguredNetwork {

    private ConfiguredNetwork() {}

    private static NetworkSettings.Redis redis(HoconConfig config) {
        return new NetworkSettings.Redis(
                config.getString("network.redis.host", "127.0.0.1").trim(),
                config.getInt("network.redis.port", 6379),
                config.getString("network.redis.user", "").trim(),
                config.getString("network.redis.password", ""),
                config.getInt("network.redis.database", 0),
                config.getBoolean("network.redis.ssl", false),
                config.getString("network.redis.channel", "uxmauction").trim());
    }

    public static NetworkSettings read(HoconConfig config) {
        Objects.requireNonNull(config, "config");

        String transport = config.getString("network.transport", "none").trim().toLowerCase(Locale.ROOT);
        NetworkSettings.Transport how =
                switch (transport) {
                    case "none" -> NetworkSettings.Transport.NONE;
                    case "sql" -> NetworkSettings.Transport.SQL;
                    case "redis" -> NetworkSettings.Transport.REDIS;
                    default ->
                        throw new IllegalArgumentException(
                                "network.transport is '" + transport + "'. It has to be none, sql or redis.");
                };

        String written = config.getString("network.server-name", "").trim();
        String serverId = written.isEmpty() ? UUID.randomUUID().toString() : written;

        return new NetworkSettings(
                how,
                serverId,
                Durations.parse(config.getString("network.poll-every", "1s")),
                Durations.parse(config.getString("network.keep-for", "5m")),
                redis(config));
    }
}
