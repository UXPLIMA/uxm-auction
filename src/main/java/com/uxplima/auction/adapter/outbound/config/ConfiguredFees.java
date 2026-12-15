package com.uxplima.auction.adapter.outbound.config;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.Permissions;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.config.HoconConfig;

public record ConfiguredFees(
        Charge listing, Charge reprice, Charge saleTax, Charge purchaseTax, Permissions permissions)
        implements FeeSchedule {

    public ConfiguredFees {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(reprice, "reprice");
        Objects.requireNonNull(saleTax, "saleTax");
        Objects.requireNonNull(purchaseTax, "purchaseTax");
        Objects.requireNonNull(permissions, "permissions");
    }

    public static ConfiguredFees read(HoconConfig config, Permissions permissions) {
        Objects.requireNonNull(config, "config");
        return new ConfiguredFees(
                Charge.read(config, "fees.listing"),
                Charge.read(config, "fees.reprice"),
                Charge.read(config, "fees.sale-tax"),
                Charge.read(config, "fees.purchase-tax"),
                permissions);
    }

    @Override
    public Money listingFee(UUID seller, Money price) {
        return listing.of(seller, price, permissions);
    }

    @Override
    public Money repriceFee(UUID seller, Money price) {
        return reprice.of(seller, price, permissions);
    }

    @Override
    public Money saleTax(UUID seller, Money price) {
        return saleTax.of(seller, price, permissions);
    }

    @Override
    public Money purchaseTax(UUID buyer, Money price) {
        return purchaseTax.of(buyer, price, permissions);
    }
}
