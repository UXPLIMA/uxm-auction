package com.uxplima.auction.application.port;

import java.util.UUID;

public interface ItemDelivery {

    boolean give(UUID player, byte[] itemData, int units);
}
