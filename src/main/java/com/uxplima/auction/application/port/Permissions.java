package com.uxplima.auction.application.port;

import java.util.UUID;

public interface Permissions {

    boolean has(UUID player, String node);

    static Permissions none() {
        return (player, node) -> false;
    }
}
