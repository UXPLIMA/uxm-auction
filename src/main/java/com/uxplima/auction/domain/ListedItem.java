package com.uxplima.auction.domain;

import java.util.Objects;

public record ListedItem(ItemIdentity identity, String plainName, String plainLore, CategoryId category) {

    public ListedItem {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(plainName, "plainName");
        Objects.requireNonNull(plainLore, "plainLore");
        Objects.requireNonNull(category, "category");
    }

    public String material() {
        return identity.material();
    }
}
