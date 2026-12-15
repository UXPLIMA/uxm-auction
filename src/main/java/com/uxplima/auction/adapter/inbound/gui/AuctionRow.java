package com.uxplima.auction.adapter.inbound.gui;

import java.util.Map;

import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.Nullable;

public interface AuctionRow extends AuctionIcons.HasIcon {

    Map<String, String> values();

    @Override
    default @Nullable ItemStack icon() {
        return null;
    }

    static AuctionRow of(Map<String, String> values) {
        Map<String, String> copied = Map.copyOf(values);
        return () -> copied;
    }

    static AuctionRow of(@Nullable ItemStack icon, Map<String, String> values) {
        Map<String, String> copied = Map.copyOf(values);
        return new AuctionRow() {

            @Override
            public Map<String, String> values() {
                return copied;
            }

            @Override
            public @Nullable ItemStack icon() {
                return icon == null ? null : icon.clone();
            }
        };
    }
}
