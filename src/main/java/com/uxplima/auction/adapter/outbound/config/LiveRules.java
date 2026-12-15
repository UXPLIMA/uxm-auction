package com.uxplima.auction.adapter.outbound.config;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class LiveRules implements HouseRules {

    private final Supplier<HouseRules> newest;

    public LiveRules(Supplier<HouseRules> newest) {
        this.newest = Objects.requireNonNull(newest, "newest");
    }

    @Override
    public boolean allowsBuyingYourOwn() {
        return newest.get().allowsBuyingYourOwn();
    }

    @Override
    public OptionalInt maxListingsPerSeller() {
        return newest.get().maxListingsPerSeller();
    }

    @Override
    public OptionalInt maxOrdersPerBuyer() {
        return newest.get().maxOrdersPerBuyer();
    }

    @Override
    public Optional<Money> minimumPrice(CurrencyId currency) {
        return newest.get().minimumPrice(currency);
    }

    @Override
    public Optional<Money> maximumPrice(CurrencyId currency) {
        return newest.get().maximumPrice(currency);
    }

    @Override
    public Duration defaultDuration() {
        return newest.get().defaultDuration();
    }

    @Override
    public Duration maximumDuration() {
        return newest.get().maximumDuration();
    }

    @Override
    public boolean allowsRetail() {
        return newest.get().allowsRetail();
    }

    @Override
    public boolean allowsCancelling() {
        return newest.get().allowsCancelling();
    }

    @Override
    public int expiryBatchSize() {
        return newest.get().expiryBatchSize();
    }

    @Override
    public Duration sweepEvery() {
        return newest.get().sweepEvery();
    }

    @Override
    public int logLines() {
        return newest.get().logLines();
    }

    @Override
    public Duration reconciliationWindow() {
        return newest.get().reconciliationWindow();
    }

    @Override
    public OptionalInt maxWatchesPerPlayer() {
        return newest.get().maxWatchesPerPlayer();
    }

    @Override
    public int watchesTold() {
        return newest.get().watchesTold();
    }

    @Override
    public int autoFillCandidates() {
        return newest.get().autoFillCandidates();
    }

    @Override
    public Money bidStep(CurrencyId currency) {
        return newest.get().bidStep(currency);
    }

    @Override
    public Duration antiSnipeWindow() {
        return newest.get().antiSnipeWindow();
    }

    @Override
    public Duration antiSnipeExtension() {
        return newest.get().antiSnipeExtension();
    }
}
