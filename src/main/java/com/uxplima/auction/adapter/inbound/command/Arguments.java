package com.uxplima.auction.adapter.inbound.command;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import org.jspecify.annotations.Nullable;

public final class Arguments {

    private Arguments() {}

    public sealed interface Priced {

        record Ok(Money money) implements Priced {}

        record NotANumber() implements Priced {}

        record NoSuchCurrency(String name) implements Priced {}
    }

    public sealed interface Timed {

        record Ok(Duration length) implements Timed {}

        record NotATime() implements Timed {}
    }

    public static Priced price(String amount, @Nullable String currency, Currencies currencies) {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencies, "currencies");

        Optional<BigDecimal> read = number(amount);
        if (read.isEmpty()) {
            return new Priced.NotANumber();
        }
        BigDecimal value = read.get();
        if (currency == null || currency.isBlank()) {
            return new Priced.Ok(new Money(currencies.preferred().id(), value));
        }
        String name = currency.trim();
        Optional<Currency> named = currencies.byId(new CurrencyId(name));
        if (named.isEmpty()) {
            return new Priced.NoSuchCurrency(name);
        }
        return new Priced.Ok(new Money(named.get().id(), value));
    }

    public static Optional<BigDecimal> number(String text) {
        Objects.requireNonNull(text, "text");
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim());
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
        return value.signum() < 0 ? Optional.empty() : Optional.of(value);
    }

    public static Timed time(@Nullable String text, Duration fallback) {
        Objects.requireNonNull(fallback, "fallback");
        if (text == null || text.isBlank()) {
            return new Timed.Ok(fallback);
        }
        return Durations.tryParse(text).<Timed>map(Timed.Ok::new).orElseGet(Timed.NotATime::new);
    }

    public static Optional<String> name(@Nullable String text) {
        return text == null || text.isBlank() ? Optional.empty() : Optional.of(text.trim());
    }

    public static Optional<UUID> id(String text) {
        Objects.requireNonNull(text, "text");
        try {
            return Optional.of(UUID.fromString(text.trim()));
        } catch (IllegalArgumentException notAnId) {
            return Optional.empty();
        }
    }
}
