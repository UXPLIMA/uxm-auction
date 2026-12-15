package com.uxplima.auction.application.port;

import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.Money;

public interface FeeSchedule {

    Money listingFee(UUID seller, Money price);

    Money repriceFee(UUID seller, Money price);

    Money saleTax(UUID seller, Money price);

    Money purchaseTax(UUID buyer, Money price);

    static FeeSchedule free() {
        return new FeeSchedule() {

            @Override
            public Money listingFee(UUID seller, Money price) {
                return Money.zero(price.currency());
            }

            @Override
            public Money repriceFee(UUID seller, Money price) {
                return Money.zero(price.currency());
            }

            @Override
            public Money saleTax(UUID seller, Money price) {
                return Money.zero(price.currency());
            }

            @Override
            public Money purchaseTax(UUID buyer, Money price) {
                return Money.zero(price.currency());
            }
        };
    }
}
