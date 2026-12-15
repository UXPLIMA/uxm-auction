package com.uxplima.auction.adapter.outbound.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class ConfiguredRules implements HouseRules {

    private final boolean buyingYourOwn;
    private final OptionalInt maxListings;
    private final OptionalInt maxOrders;
    private final OptionalInt maxWatches;
    private final int watchesTold;
    private final Map<String, Money> minimum;
    private final Map<String, Money> maximum;
    private final Duration defaultDuration;
    private final Duration maximumDuration;
    private final boolean retail;
    private final boolean cancelling;
    private final int expiryBatch;
    private final int autoFillCandidates;
    private final int logLines;
    private final Duration reconciliation;
    private final Duration sweep;
    private final Map<String, Money> step;
    private final Duration snipeWindow;
    private final Duration snipeExtension;

    private ConfiguredRules(HoconConfig config) {
        buyingYourOwn = config.getBoolean("house.allow-buying-your-own", false);
        maxListings = limit(config.getInt("house.max-listings-per-seller", 0));
        maxOrders = limit(config.getInt("house.max-orders-per-buyer", 0));
        maxWatches = limit(config.getInt("house.max-watches-per-player", 0));
        watchesTold = Math.max(1, config.getInt("house.work.watches-told", 20));
        minimum = money(config, "house.price.minimum");
        maximum = money(config, "house.price.maximum");
        defaultDuration = Durations.parse(config.getString("house.listing.default-duration", "2d"));
        maximumDuration = Durations.parse(config.getString("house.listing.maximum-duration", "7d"));
        retail = config.getBoolean("house.allow-retail", true);
        cancelling = config.getBoolean("house.allow-cancelling", true);
        expiryBatch = Math.max(1, config.getInt("house.work.expiry-batch-size", 200));
        autoFillCandidates = Math.max(1, config.getInt("house.work.auto-fill-candidates", 20));
        logLines = Math.max(1, config.getInt("admin.log-lines", 10));
        reconciliation = Durations.parse(config.getString("house.work.reconciliation-window", "5m"));
        sweep = atLeastASecond(Durations.parse(config.getString("house.work.sweep-every", "1m")));
        step = money(config, "house.bidding.step");
        snipeWindow = Durations.parse(config.getString("house.bidding.anti-snipe.window", "0s"));
        snipeExtension = Durations.parse(config.getString("house.bidding.anti-snipe.extension", "0s"));
    }

    public static ConfiguredRules read(HoconConfig config) {
        return new ConfiguredRules(Objects.requireNonNull(config, "config"));
    }

    @Override
    public boolean allowsBuyingYourOwn() {
        return buyingYourOwn;
    }

    @Override
    public OptionalInt maxListingsPerSeller() {
        return maxListings;
    }

    @Override
    public OptionalInt maxOrdersPerBuyer() {
        return maxOrders;
    }

    @Override
    public Optional<Money> minimumPrice(CurrencyId currency) {
        return Optional.ofNullable(minimum.get(currency.value()));
    }

    @Override
    public Optional<Money> maximumPrice(CurrencyId currency) {
        return Optional.ofNullable(maximum.get(currency.value()));
    }

    @Override
    public Duration defaultDuration() {
        return defaultDuration;
    }

    @Override
    public Duration maximumDuration() {
        return maximumDuration;
    }

    @Override
    public boolean allowsRetail() {
        return retail;
    }

    @Override
    public boolean allowsCancelling() {
        return cancelling;
    }

    @Override
    public int expiryBatchSize() {
        return expiryBatch;
    }

    @Override
    public OptionalInt maxWatchesPerPlayer() {
        return maxWatches;
    }

    @Override
    public int watchesTold() {
        return watchesTold;
    }

    @Override
    public int autoFillCandidates() {
        return autoFillCandidates;
    }

    @Override
    public Duration sweepEvery() {
        return sweep;
    }

    @Override
    public int logLines() {
        return logLines;
    }

    @Override
    public Duration reconciliationWindow() {
        return reconciliation;
    }

    @Override
    public Money bidStep(CurrencyId currency) {
        return step.getOrDefault(currency.value(), Money.zero(currency));
    }

    @Override
    public Duration antiSnipeWindow() {
        return snipeWindow;
    }

    @Override
    public Duration antiSnipeExtension() {
        return snipeExtension;
    }

    private static Map<String, Money> money(HoconConfig config, String path) {
        Map<String, Money> read = new LinkedHashMap<>();
        ConfigurationNode section = config.nodeAt((Object[]) path.split("\\.", -1));
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                section.childrenMap().entrySet()) {
            String currency = String.valueOf(entry.getKey());
            String amount = Objects.requireNonNullElse(entry.getValue().getString("0"), "0");
            try {
                read.put(currency, new Money(new CurrencyId(currency), new BigDecimal(amount.trim())));
            } catch (NumberFormatException wrong) {
                throw new IllegalArgumentException(path + "." + currency + " is not an amount: " + amount, wrong);
            }
        }
        return Map.copyOf(read);
    }

    private static Duration atLeastASecond(Duration asked) {
        return asked.compareTo(Duration.ofSeconds(1)) < 0 ? Duration.ofSeconds(1) : asked;
    }

    private static OptionalInt limit(int value) {
        return value < 1 ? OptionalInt.empty() : OptionalInt.of(value);
    }
}
