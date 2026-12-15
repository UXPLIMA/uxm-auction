package com.uxplima.auction.domain;

import java.util.Objects;

public record ItemIdentity(String material, ItemFingerprint enchanted, ItemFingerprint exact) {

    public ItemIdentity {
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(enchanted, "enchanted");
        Objects.requireNonNull(exact, "exact");
        if (material.isBlank()) {
            throw new IllegalArgumentException("material must not be blank");
        }
    }

    public boolean matches(ItemIdentity wanted, MatchStrictness level) {
        Objects.requireNonNull(wanted, "wanted");
        Objects.requireNonNull(level, "level");
        return switch (level) {
            case MATERIAL -> material.equals(wanted.material);
            case ENCHANTED -> enchanted.equals(wanted.enchanted);
            case EXACT -> exact.equals(wanted.exact);
        };
    }

    public String columnValue(MatchStrictness level) {
        Objects.requireNonNull(level, "level");
        return switch (level) {
            case MATERIAL -> material;
            case ENCHANTED -> enchanted.value();
            case EXACT -> exact.value();
        };
    }
}
