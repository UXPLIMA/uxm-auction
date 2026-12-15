package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;

import com.uxplima.auction.domain.ItemFingerprint;
import com.uxplima.auction.domain.PricePoint;

public interface PriceHistory {

    void sold(PricePoint point);

    List<PricePoint> of(ItemFingerprint item, int limit);

    int forget(Instant before);
}
