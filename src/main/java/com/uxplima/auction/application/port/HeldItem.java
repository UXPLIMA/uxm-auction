package com.uxplima.auction.application.port;

import java.util.Optional;

import com.uxplima.auction.domain.ListedItem;

public interface HeldItem {

    ListedItem describe();

    int amount();

    Optional<byte[]> take(int units);
}
