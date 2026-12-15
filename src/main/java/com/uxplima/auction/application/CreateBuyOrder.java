package com.uxplima.auction.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.EscrowPurpose;
import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class CreateBuyOrder {

    private final OrderBook orders;
    private final EscrowLedger escrow;
    private final Mailbox mailbox;
    private final Currencies currencies;
    private final HouseLock lock;
    private final HouseRules rules;

    public CreateBuyOrder(
            OrderBook orders,
            EscrowLedger escrow,
            Mailbox mailbox,
            Currencies currencies,
            HouseLock lock,
            HouseRules rules) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public record Request(
            UUID buyer,
            String buyerName,
            ItemIdentity wanted,
            MatchStrictness strictness,
            Money unitPrice,
            int amount,
            boolean autoFill,
            Duration duration) {

        public Request {
            Objects.requireNonNull(buyer, "buyer");
            Objects.requireNonNull(buyerName, "buyerName");
            Objects.requireNonNull(wanted, "wanted");
            Objects.requireNonNull(strictness, "strictness");
            Objects.requireNonNull(unitPrice, "unitPrice");
            Objects.requireNonNull(duration, "duration");
        }

        Money total() {
            return unitPrice.times(amount);
        }
    }

    public sealed interface Outcome {

        record Ordered(BuyOrder order, Money held) implements Outcome {}

        record HouseIsLocked() implements Outcome {}

        record NothingToBuy() implements Outcome {}

        record TooManyOrders(int limit) implements Outcome {}

        record CurrencyNotReady(CurrencyId currency) implements Outcome {}

        record PriceNotWhole(Money price) implements Outcome {}

        record PriceTooLow(Money minimum) implements Outcome {}

        record PriceTooHigh(Money maximum) implements Outcome {}

        record BadDuration(Duration limit) implements Outcome {}

        record CannotAfford(Money total, Money balance) implements Outcome {}

        record PaymentFailed() implements Outcome {}

        record NotOrdered(String reason) implements Outcome {}
    }

    public Outcome run(Request request, Instant now) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(now, "now");

        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }
        CurrencyId wanted = request.unitPrice().currency();
        Optional<Currency> ready = currencies.byId(wanted);
        if (ready.isEmpty()) {
            return new Outcome.CurrencyNotReady(wanted);
        }
        Currency currency = ready.get();

        Optional<Outcome> refused = check(request, currency);
        if (refused.isPresent()) {
            return refused.get();
        }

        Money total = request.total();
        Money balance = currency.balanceOf(request.buyer());
        if (!balance.isAtLeast(total)) {
            return new Outcome.CannotAfford(total, balance);
        }
        if (!currency.take(request.buyer(), total)) {
            return new Outcome.PaymentFailed();
        }

        OrderId id = new OrderId(UUID.randomUUID());
        Escrow held = escrow.hold(
                request.buyer(), total, EscrowPurpose.BUY_ORDER, id.value().toString(), now);
        BuyOrder order = new BuyOrder(
                id,
                request.buyer(),
                request.buyerName(),
                request.wanted(),
                request.strictness(),
                request.unitPrice(),
                request.amount(),
                request.amount(),
                request.autoFill(),
                OrderState.OPEN,
                now,
                now.plus(request.duration()));
        try {
            orders.insert(order, held.id());
        } catch (RuntimeException failure) {
            giveTheMoneyBack(held, currency, now);
            return new Outcome.NotOrdered(String.valueOf(failure.getMessage()));
        }
        return new Outcome.Ordered(order, total);
    }

    private Optional<Outcome> check(Request request, Currency currency) {
        if (request.amount() < 1) {
            return Optional.of(new Outcome.NothingToBuy());
        }
        Money price = request.unitPrice();
        if (!price.isPositive()) {
            return Optional.of(
                    new Outcome.PriceTooLow(rules.minimumPrice(price.currency()).orElse(price)));
        }
        if (currency.isWhole() && (hasAFraction(price) || hasAFraction(request.total()))) {
            return Optional.of(new Outcome.PriceNotWhole(price));
        }
        Optional<Money> least = rules.minimumPrice(price.currency());
        if (least.isPresent() && !price.isAtLeast(least.get())) {
            return Optional.of(new Outcome.PriceTooLow(least.get()));
        }
        Optional<Money> most = rules.maximumPrice(price.currency());
        if (most.isPresent() && price.isMoreThan(most.get())) {
            return Optional.of(new Outcome.PriceTooHigh(most.get()));
        }
        Duration limit = rules.maximumDuration();
        Duration asked = request.duration();
        if (asked.isZero() || asked.isNegative() || asked.compareTo(limit) > 0) {
            return Optional.of(new Outcome.BadDuration(limit));
        }
        OptionalInt allowed = rules.maxOrdersPerBuyer();
        if (allowed.isPresent() && orders.countOpenOf(request.buyer()) >= allowed.getAsInt()) {
            return Optional.of(new Outcome.TooManyOrders(allowed.getAsInt()));
        }
        return Optional.empty();
    }

    private void giveTheMoneyBack(Escrow held, Currency currency, Instant now) {
        if (!escrow.release(held.id(), now)) {
            return;
        }
        if (!currency.paysOffline() || !currency.give(held.owner(), held.amount())) {
            mailbox.putMoney(held.owner(), held.amount(), MailboxReason.ORDER_REFUND, now);
        }
    }

    private static boolean hasAFraction(Money money) {
        return money.amount().stripTrailingZeros().scale() > 0;
    }
}
