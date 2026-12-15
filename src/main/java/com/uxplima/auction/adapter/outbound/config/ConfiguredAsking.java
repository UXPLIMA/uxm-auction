package com.uxplima.auction.adapter.outbound.config;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.config.HoconConfig;

public record ConfiguredAsking(Duration waitFor, String stopWord) {

    public ConfiguredAsking {
        Objects.requireNonNull(waitFor, "waitFor");
        Objects.requireNonNull(stopWord, "stopWord");
        if (waitFor.isNegative() || waitFor.isZero()) {
            throw new IllegalArgumentException("asking.wait-for must be longer than nothing");
        }
        if (stopWord.isBlank()) {
            throw new IllegalArgumentException("asking.stop-word must not be empty");
        }
    }

    public static ConfiguredAsking read(HoconConfig config) {
        Objects.requireNonNull(config, "config");
        return new ConfiguredAsking(
                Durations.parse(config.getString("asking.wait-for", "60s")),
                config.getString("asking.stop-word", "cancel").trim());
    }
}
