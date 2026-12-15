package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.EscrowLedger;
import com.uxplima.auction.application.port.HeldItem;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class FillBuyOrder {

    private final OrderBook orders;
    private final EscrowLedger escrow;
    private final Mailbox mailbox;
    private final Currencies currencies;
    private final HouseLock lock;
    private final HouseRules rules;
    private final Payout payout;

    public FillBuyOrder(
            OrderBook orders,
            EscrowLedger escrow,
            Mailbox mailbox,
            Currencies currencies,
            HouseLock lock,
            HouseRules rules,
            Payout payout) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.escrow = Objects.requireNonNull(escrow, "escrow");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.payout = Objects.requireNonNull(payout, "payout");
    }

    public sealed interface Outcome {

        record Filled(BuyOrder order, int units, Money earned, MailboxId delivery) implements Outcome {}

        record Gone() implements Outcome {}

        record HouseIsLocked() implements Outcome {}

        record WrongItem() implements Outcome {}

        record YourOwn() implements Outcome {}

        record NothingToFill() implements Outcome {}

        record CurrencyNotReady(CurrencyId currency) implements Outcome {}

        record ItemGone() implements Outcome {}

        record NotPaid(int units, Money owed) implements Outcome {}
    }

    public Outcome run(OrderId id, UUID seller, int wanted, HeldItem held, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(now, "now");

        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }
        Optional<BuyOrder> found = orders.byId(id).filter(order -> order.state() == OrderState.OPEN);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        BuyOrder order = found.get();
        if (order.isExpiredAt(now)) {
            return new Outcome.Gone();
        }
        if (order.buyer().equals(seller) && !rules.allowsBuyingYourOwn()) {
            return new Outcome.YourOwn();
        }
        if (!held.describe().identity().matches(order.wanted(), order.strictness())) {
            return new Outcome.WrongItem();
        }
        int units = Math.min(order.fillableWith(held.amount()), Math.max(wanted, 0));
        if (units < 1) {
            return new Outcome.NothingToFill();
        }
        Optional<Currency> ready = currencies.byId(order.unitPrice().currency());
        if (ready.isEmpty()) {
            return new Outcome.CurrencyNotReady(order.unitPrice().currency());
        }

        Optional<EscrowId> row = orders.escrowOf(id);
        Optional<byte[]> taken = held.take(units);
        if (taken.isEmpty()) {
            return new Outcome.ItemGone();
        }
        byte[] itemData = taken.get();

        OrderBook.Filled filled = orders.fill(id, units, itemData, now);
        if (!(filled instanceof OrderBook.Filled.Taken won)) {
            mailbox.putItem(seller, itemData, units, MailboxReason.ORDER_REFUND, now);
            return filled instanceof OrderBook.Filled.NotEnough ? new Outcome.NothingToFill() : new Outcome.Gone();
        }

        Money price = order.unitPrice().times(units);
        EscrowLedger.Paid paid =
                row.isEmpty() ? new EscrowLedger.Paid.Gone() : escrow.payPart(row.get(), seller, price, now);
        if (paid instanceof EscrowLedger.Paid.Gone) {
            return new Outcome.NotPaid(units, price);
        }
        if (paid instanceof EscrowLedger.Paid.Part rest) {
            orders.moveEscrow(id, rest.rest().id());
        }
        Money earned = payout.toSeller(seller, price, id.toString(), now);
        return new Outcome.Filled(won.order(), units, earned, won.delivery().orElseThrow());
    }
}
