package com.uxplima.auction.adapter.outbound.config;

import java.util.Objects;

import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;

public final class ConfiguredDatabase {

    private ConfiguredDatabase() {}

    public static StorageSettings read(HoconConfig config) {
        Objects.requireNonNull(config, "config");
        return StorageSettings.read(config, "storage", "auction.db", "auction_");
    }
}
