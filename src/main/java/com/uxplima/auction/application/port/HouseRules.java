package com.uxplima.auction.application.port;

import java.time.Duration;
import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public interface HouseRules {

    boolean allowsBuyingYourOwn();

    OptionalInt maxListingsPerSeller();

    OptionalInt maxOrdersPerBuyer();

    OptionalInt maxWatchesPerPlayer();

    Optional<Money> minimumPrice(CurrencyId currency);

    Optional<Money> maximumPrice(CurrencyId currency);

    Duration defaultDuration();

    Duration maximumDuration();

    boolean allowsRetail();

    boolean allowsCancelling();

    int expiryBatchSize();

    Duration sweepEvery();

    int logLines();

    Duration reconciliationWindow();

    int autoFillCandidates();

    int watchesTold();

    Money bidStep(CurrencyId currency);

    Duration antiSnipeWindow();

    Duration antiSnipeExtension();
}
