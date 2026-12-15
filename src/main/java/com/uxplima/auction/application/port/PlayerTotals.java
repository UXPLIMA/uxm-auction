package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public interface PlayerTotals {

    void sold(UUID seller, Money earned, Instant now);

    Totals of(UUID player);

    record Totals(long sales, Map<CurrencyId, Money> earned) {

        private static final Totals NOTHING = new Totals(0, Map.of());

        public Totals {
            Objects.requireNonNull(earned, "earned");
            if (sales < 0) {
                throw new IllegalArgumentException("sales must not be negative, got: " + sales);
            }
            earned = Map.copyOf(earned);
        }

        public static Totals nothing() {
            return NOTHING;
        }

        public Money in(CurrencyId currency) {
            Objects.requireNonNull(currency, "currency");
            return earned.getOrDefault(currency, Money.zero(currency));
        }
    }
}
