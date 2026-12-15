package com.uxplima.auction.adapter.outbound.config;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.uxmlib.condition.currency.Money;

public final class LiveFees implements FeeSchedule {

    private final Supplier<FeeSchedule> newest;

    public LiveFees(Supplier<FeeSchedule> newest) {
        this.newest = Objects.requireNonNull(newest, "newest");
    }

    @Override
    public Money listingFee(UUID seller, Money price) {
        return newest.get().listingFee(seller, price);
    }

    @Override
    public Money repriceFee(UUID seller, Money price) {
        return newest.get().repriceFee(seller, price);
    }

    @Override
    public Money saleTax(UUID seller, Money price) {
        return newest.get().saleTax(seller, price);
    }

    @Override
    public Money purchaseTax(UUID buyer, Money price) {
        return newest.get().purchaseTax(buyer, price);
    }
}
