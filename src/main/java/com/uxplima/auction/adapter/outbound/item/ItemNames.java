package com.uxplima.auction.adapter.outbound.item;

import java.util.Locale;
import java.util.Objects;

public final class ItemNames {

    private ItemNames() {}

    public static String readable(String material) {
        Objects.requireNonNull(material, "material");
        String bare = material.substring(material.indexOf(':') + 1);
        StringBuilder built = new StringBuilder(bare.length());
        for (String word : bare.split("_", -1)) {
            if (word.isEmpty()) {
                continue;
            }
            if (built.length() > 0) {
                built.append(' ');
            }
            built.append(Character.toUpperCase(word.charAt(0)));
            built.append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return built.length() == 0 ? bare : built.toString();
    }
}
