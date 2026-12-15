package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.Optional;

public interface HouseLock {

    boolean isLocked();

    Optional<String> lockedBy();

    void lock(String by, Instant now);

    void unlock();
}
