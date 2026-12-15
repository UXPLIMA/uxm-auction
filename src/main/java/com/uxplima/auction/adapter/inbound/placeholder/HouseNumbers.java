package com.uxplima.auction.adapter.inbound.placeholder;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

import com.uxplima.auction.application.port.HouseFacts;
import com.uxplima.auction.application.port.PlayerTotals;
import com.uxplima.auction.domain.CategoryId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class HouseNumbers {

    @FunctionalInterface
    public interface Away {
        void run(Runnable work);
    }

    private final Duration freshFor;
    private final Supplier<Instant> clock;

    private final Kept<String, HouseFacts.Numbers> house;
    private final Kept<UUID, HouseFacts.Mine> mine;
    private final Kept<UUID, PlayerTotals.Totals> finished;
    private final Kept<String, Integer> categories;
    private final Kept<String, Optional<Money>> prices;

    public HouseNumbers(HouseFacts facts, PlayerTotals totals, Away away, Duration freshFor, Supplier<Instant> clock) {
        Objects.requireNonNull(facts, "facts");
        Objects.requireNonNull(totals, "totals");
        Objects.requireNonNull(away, "away");
        this.freshFor = Objects.requireNonNull(freshFor, "freshFor");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.house = new Kept<>(away, ignored -> facts.numbers());
        this.mine = new Kept<>(away, facts::mine);
        this.finished = new Kept<>(away, totals::of);
        this.categories = new Kept<>(away, name -> facts.inCategory(new CategoryId(name)));
        this.prices = new Kept<>(away, facts::topPrice);
    }

    public Optional<HouseFacts.Numbers> house() {
        return house.of("the house", now());
    }

    public Optional<HouseFacts.Mine> mine(UUID player) {
        Objects.requireNonNull(player, "player");
        return mine.of(player, now());
    }

    public Optional<PlayerTotals.Totals> finished(UUID player) {
        Objects.requireNonNull(player, "player");
        return finished.of(player, now());
    }

    public Optional<Integer> inCategory(String category) {
        Objects.requireNonNull(category, "category");
        return categories.of(category, now());
    }

    public Optional<Optional<Money>> topPrice(String material) {
        Objects.requireNonNull(material, "material");
        return prices.of(material, now());
    }

    public void forget(Instant before) {
        Objects.requireNonNull(before, "before");
        house.forget(before);
        mine.forget(before);
        finished.forget(before);
        categories.forget(before);
        prices.forget(before);
    }

    private Instant now() {
        return Objects.requireNonNull(clock.get(), "clock");
    }

    private final class Kept<K, V> {

        private final Away away;
        private final Function<K, V> read;
        private final Map<K, Held<V>> known = new ConcurrentHashMap<>();
        private final Set<K> reading = ConcurrentHashMap.newKeySet();

        private Kept(Away away, Function<K, V> read) {
            this.away = away;
            this.read = read;
        }

        private Optional<V> of(K key, Instant now) {
            Held<V> held = known.get(key);
            if (held == null || held.readAt().plus(freshFor).isBefore(now)) {
                readAgain(key, now);
            }
            if (held == null) {
                return Optional.empty();
            }
            known.put(key, new Held<>(held.value(), held.readAt(), now));
            return Optional.of(held.value());
        }

        private void readAgain(K key, Instant now) {
            if (!reading.add(key)) {
                return;
            }
            away.run(() -> {
                try {
                    known.put(key, new Held<>(read.apply(key), clock.get(), now));
                } finally {
                    reading.remove(key);
                }
            });
        }

        private void forget(Instant before) {
            known.entrySet().removeIf(entry -> entry.getValue().askedAt().isBefore(before));
        }
    }

    private record Held<V>(V value, Instant readAt, Instant askedAt) {}
}
