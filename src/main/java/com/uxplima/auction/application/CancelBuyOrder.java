package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.Money;

public final class CancelBuyOrder {

    private final OrderBook orders;
    private final EscrowLedger escrow;
    private final Mailbox mailbox;
    private final Currencies currencies;
    private final HouseLock lock;

    public CancelBuyOrder(
            OrderBook orders, EscrowLedger escrow, Mailbox mailbox, Currencies currencies, HouseLock lock) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lock = Objects.requireNonNull(lock, "lock");
    }

    public sealed interface Outcome {

        record Cancelled(BuyOrder order, Money refunded) implements Outcome {}

        record Gone() implements Outcome {}

        record NotYours() implements Outcome {}

        record HouseIsLocked() implements Outcome {}
    }

    public Outcome cancel(OrderId id, UUID buyer, Instant now) {
        Objects.requireNonNull(buyer, "buyer");
        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }
        Optional<BuyOrder> found = open(id);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        if (!found.get().buyer().equals(buyer)) {
            return new Outcome.NotYours();
        }
        return end(id, OrderState.CANCELLED, found.get().buyerName(), now);
    }

    public Outcome remove(OrderId id, String operator, Instant now) {
        Objects.requireNonNull(operator, "operator");
        if (open(id).isEmpty()) {
            return new Outcome.Gone();
        }
        return end(id, OrderState.REMOVED, operator, now);
    }

    public Outcome expire(OrderId id, Instant now) {
        if (open(id).isEmpty()) {
            return new Outcome.Gone();
        }
        return end(id, OrderState.EXPIRED, "the house", now);
    }

    private Optional<BuyOrder> open(OrderId id) {
        Objects.requireNonNull(id, "id");
        return orders.byId(id).filter(order -> order.state() == OrderState.OPEN);
    }

    private Outcome end(OrderId id, OrderState into, String by, Instant now) {
        Optional<EscrowId> row = orders.escrowOf(id);
        OrderBook.Closed closed = orders.close(id, into, by, now);
        if (!(closed instanceof OrderBook.Closed.Taken taken)) {
            return new Outcome.Gone();
        }
        Money nothing = Money.zero(taken.order().unitPrice().currency());
        Money refunded = row.map(held -> giveTheMoneyBack(held, nothing, now)).orElse(nothing);
        return new Outcome.Cancelled(taken.order(), refunded);
    }

    private Money giveTheMoneyBack(EscrowId id, Money nothing, Instant now) {
        Optional<Escrow> row = escrow.byId(id);
        if (row.isEmpty() || !escrow.release(id, now)) {
            return nothing;
        }
        Escrow held = row.get();
        Optional<Currency> currency = currencies.byId(held.amount().currency());
        if (currency.isEmpty()
                || !currency.get().paysOffline()
                || !currency.get().give(held.owner(), held.amount())) {
            mailbox.putMoney(held.owner(), held.amount(), MailboxReason.ORDER_REFUND, now);
        }
        return held.amount();
    }
}
