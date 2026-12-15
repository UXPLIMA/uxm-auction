package com.uxplima.auction.adapter.inbound.placeholder;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.application.port.HouseFacts;
import com.uxplima.auction.application.port.PlayerTotals;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import org.jspecify.annotations.Nullable;

public final class PlaceholderAnswers {

    private static final String MINE = "my_";
    private static final String CATEGORY = "category_";
    private static final String TOP_PRICE = "top_price_";
    private static final String EARNINGS = "earnings_";

    public record Words(String waiting, String none) {

        public Words {
            Objects.requireNonNull(waiting, "waiting");
            Objects.requireNonNull(none, "none");
        }
    }

    private final HouseNumbers numbers;
    private final MoneyWords money;
    private final Words words;

    public PlaceholderAnswers(HouseNumbers numbers, MoneyWords money, Words words) {
        this.numbers = Objects.requireNonNull(numbers, "numbers");
        this.money = Objects.requireNonNull(money, "money");
        this.words = Objects.requireNonNull(words, "words");
    }

    public Optional<String> of(@Nullable UUID viewer, String name) {
        Objects.requireNonNull(name, "name");
        String asked = name.toLowerCase(Locale.ROOT).trim();
        return switch (asked) {
            case "listings" -> Optional.of(house(HouseFacts.Numbers::listings));
            case "auctions" -> Optional.of(house(HouseFacts.Numbers::auctions));
            case "orders" -> Optional.of(house(HouseFacts.Numbers::orders));
            case "mailbox" -> Optional.of(house(HouseFacts.Numbers::mailbox));
            default -> longer(viewer, asked);
        };
    }

    private Optional<String> longer(@Nullable UUID viewer, String asked) {
        if (asked.startsWith(MINE)) {
            return mine(viewer, asked.substring(MINE.length()));
        }
        if (asked.startsWith(CATEGORY)) {
            String category = asked.substring(CATEGORY.length());
            return category.isEmpty()
                    ? Optional.empty()
                    : Optional.of(
                            numbers.inCategory(category).map(String::valueOf).orElse(words.waiting()));
        }
        if (asked.startsWith(TOP_PRICE)) {
            String material = asked.substring(TOP_PRICE.length());
            return material.isEmpty() ? Optional.empty() : Optional.of(price(material));
        }
        return Optional.empty();
    }

    private Optional<String> mine(@Nullable UUID viewer, String what) {
        if (viewer == null) {
            return Optional.empty();
        }
        Optional<HouseFacts.Mine> found = numbers.mine(viewer);
        return switch (what) {
            case "listings" ->
                Optional.of(found.map(HouseFacts.Mine::listings)
                        .map(String::valueOf)
                        .orElse(words.waiting()));
            case "bids" ->
                Optional.of(
                        found.map(HouseFacts.Mine::bids).map(String::valueOf).orElse(words.waiting()));
            case "orders" ->
                Optional.of(
                        found.map(HouseFacts.Mine::orders).map(String::valueOf).orElse(words.waiting()));
            case "mailbox" ->
                Optional.of(
                        found.map(HouseFacts.Mine::mailbox).map(String::valueOf).orElse(words.waiting()));
            case "sales" ->
                Optional.of(sold(viewer)
                        .map(PlayerTotals.Totals::sales)
                        .map(String::valueOf)
                        .orElse(words.waiting()));
            default -> earnings(viewer, what);
        };
    }

    private Optional<String> earnings(UUID viewer, String what) {
        if (!what.startsWith(EARNINGS)) {
            return Optional.empty();
        }
        String currency = what.substring(EARNINGS.length());
        if (currency.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(sold(viewer)
                .map(totals -> money.ofServer(totals.in(new CurrencyId(currency))))
                .orElse(words.waiting()));
    }

    private Optional<PlayerTotals.Totals> sold(UUID viewer) {
        return numbers.finished(viewer);
    }

    private String price(String material) {
        Optional<Optional<Money>> read = numbers.topPrice(material.toUpperCase(Locale.ROOT));
        if (read.isEmpty()) {
            return words.waiting();
        }
        return read.get().map(money::of).orElse(words.none());
    }

    private String house(java.util.function.ToIntFunction<HouseFacts.Numbers> which) {
        return numbers.house()
                .map(found -> String.valueOf(which.applyAsInt(found)))
                .orElse(words.waiting());
    }
}
