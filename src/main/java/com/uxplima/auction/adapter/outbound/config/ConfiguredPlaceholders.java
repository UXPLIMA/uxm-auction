package com.uxplima.auction.adapter.outbound.config;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.config.HoconConfig;

public record ConfiguredPlaceholders(
        boolean enabled, String identifier, Duration freshFor, String waiting, String none) {

    public ConfiguredPlaceholders {
        Objects.requireNonNull(identifier, "identifier");
        Objects.requireNonNull(freshFor, "freshFor");
        Objects.requireNonNull(waiting, "waiting");
        Objects.requireNonNull(none, "none");
        if (identifier.isBlank()) {
            throw new IllegalArgumentException("placeholders.identifier must not be empty");
        }
        if (freshFor.isNegative() || freshFor.isZero()) {
            throw new IllegalArgumentException("placeholders.fresh-for must be longer than nothing");
        }
    }

    public static ConfiguredPlaceholders read(HoconConfig config) {
        Objects.requireNonNull(config, "config");
        return new ConfiguredPlaceholders(
                config.getBoolean("placeholders.enabled", true),
                config.getString("placeholders.identifier", "uxmauction").trim(),
                Durations.parse(config.getString("placeholders.fresh-for", "10s")),
                config.getString("placeholders.waiting", "..."),
                config.getString("placeholders.none", "-"));
    }
}
