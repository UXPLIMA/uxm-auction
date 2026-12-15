package com.uxplima.auction.adapter.outbound.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmlib.config.HoconConfig;

public record ConfiguredItemLines(List<String> hidden) {

    private static final List<String> BY_DEFAULT = List.of(
            "attribute_modifiers",
            "unbreakable",
            "tool",
            "weapon",
            "equippable",
            "glider",
            "blocks_attacks",
            "damage_resistant",
            "can_break",
            "can_place_on",
            "repairable",
            "enchantable",
            "jukebox_playable",
            "instrument",
            "dyed_color",
            "map_id");

    public ConfiguredItemLines {
        hidden = List.copyOf(Objects.requireNonNull(hidden, "hidden"));
    }

    public static ConfiguredItemLines read(HoconConfig config) {
        Objects.requireNonNull(config, "config");
        if (config.nodeAt("item", "hide-lines").virtual()) {
            return new ConfiguredItemLines(BY_DEFAULT);
        }
        List<String> kept = new ArrayList<>();
        for (String one : config.getList("item.hide-lines", String.class)) {
            String name = one.trim();
            if (!name.isEmpty()) {
                kept.add(name);
            }
        }
        return new ConfiguredItemLines(kept);
    }
}
