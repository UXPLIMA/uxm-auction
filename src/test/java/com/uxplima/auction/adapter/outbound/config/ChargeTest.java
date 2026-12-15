package com.uxplima.auction.adapter.outbound.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.uxplima.auction.application.port.Permissions;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import org.junit.jupiter.api.Test;

class ChargeTest {

    private static final CurrencyId COINS = new CurrencyId("coins");
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private Set<String> held = Set.of();
    private final Permissions permissions = (player, node) -> held.contains(node);

    @Test
    void aPercentChargeIsAShareOfThePrice() {
        Charge tax = new Charge(Charge.Kind.PERCENT, new BigDecimal("5"), null, null, Map.of());

        assertThat(tax.of(PLAYER, Money.of(COINS, "200"), permissions)).isEqualTo(Money.of(COINS, "10"));
    }

    @Test
    void aFlatChargeIgnoresThePrice() {
        Charge fee = new Charge(Charge.Kind.FLAT, new BigDecimal("3"), null, null, Map.of());

        assertThat(fee.of(PLAYER, Money.of(COINS, "1000"), permissions)).isEqualTo(Money.of(COINS, "3"));
    }

    @Test
    void theMinimumAndTheCapBoundTheCharge() {
        Charge tax = new Charge(
                Charge.Kind.PERCENT, new BigDecimal("10"), new BigDecimal("2"), new BigDecimal("50"), Map.of());

        assertThat(tax.of(PLAYER, Money.of(COINS, "5"), permissions)).isEqualTo(Money.of(COINS, "2"));
        assertThat(tax.of(PLAYER, Money.of(COINS, "100"), permissions)).isEqualTo(Money.of(COINS, "10"));
        assertThat(tax.of(PLAYER, Money.of(COINS, "10000"), permissions)).isEqualTo(Money.of(COINS, "50"));
    }

    @Test
    void theLowestGroupRateThePlayerHoldsApplies() {
        Charge tax = new Charge(
                Charge.Kind.PERCENT,
                new BigDecimal("10"),
                new BigDecimal("1"),
                null,
                Map.of("fee.vip", new BigDecimal("5"), "fee.mvp", BigDecimal.ZERO));

        held = Set.of("fee.vip");
        assertThat(tax.of(PLAYER, Money.of(COINS, "100"), permissions)).isEqualTo(Money.of(COINS, "5"));

        held = Set.of("fee.vip", "fee.mvp");
        assertThat(tax.of(PLAYER, Money.of(COINS, "100"), permissions)).isEqualTo(Money.zero(COINS));
    }

    @Test
    void aNegativeChargeIsRefused() {
        assertThatThrownBy(() -> new Charge(Charge.Kind.FLAT, new BigDecimal("-1"), null, null, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(Charge.free().of(PLAYER, Money.of(COINS, "10"), permissions)).isEqualTo(Money.zero(COINS));
    }
}
