package com.uxplima.auction.adapter.inbound.gui;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.uxmlib.condition.currency.CurrencyId;

public record Ticket(
        ListingKind kind,
        CurrencyId currency,
        BigDecimal price,
        int units,
        boolean retail,
        Duration duration,
        MatchStrictness match,
        boolean autoFill,
        Hand hand,
        String menu) {

    public Ticket {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(match, "match");
        Objects.requireNonNull(hand, "hand");
        Objects.requireNonNull(menu, "menu");
    }

    public record Hand(String item, String material, int held, ItemIdentity identity) {

        public Hand {
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(material, "material");
            Objects.requireNonNull(identity, "identity");
        }
    }

    public Ticket withKind(ListingKind kind) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }

    public Ticket withCurrency(CurrencyId currency) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }

    public Ticket withPrice(BigDecimal price) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }

    public Ticket withUnits(int units) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }

    public Ticket withRetail(boolean retail) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }

    public Ticket withDuration(Duration duration) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }

    public Ticket withMatch(MatchStrictness match) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }

    public Ticket withAutoFill(boolean autoFill) {
        return new Ticket(kind, currency, price, units, retail, duration, match, autoFill, hand, menu);
    }
}
