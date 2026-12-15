package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.ItemDelivery;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.domain.MailboxEntry;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;

public final class ClaimFromMailbox {

    private final Mailbox mailbox;
    private final ItemDelivery delivery;
    private final Currencies currencies;
    private final HouseLock lock;

    public ClaimFromMailbox(Mailbox mailbox, ItemDelivery delivery, Currencies currencies, HouseLock lock) {
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lock = Objects.requireNonNull(lock, "lock");
    }

    public sealed interface Outcome {

        record TookItem(MailboxEntry row, int units) implements Outcome {}

        record TookMoney(MailboxEntry row, Money amount) implements Outcome {}

        record Gone() implements Outcome {}

        record NotYours() implements Outcome {}

        record HouseIsLocked() implements Outcome {}

        record NoRoom(int units) implements Outcome {}

        record CurrencyNotReady(CurrencyId currency) implements Outcome {}

        record CouldNotPay(Money amount) implements Outcome {}
    }

    public boolean handOver(BuyListing.Outcome purchase, UUID buyer, Instant now) {
        Objects.requireNonNull(purchase, "purchase");
        if (!(purchase instanceof BuyListing.Outcome.Bought bought)) {
            return true;
        }
        return run(bought.sale().delivery(), buyer, now) instanceof Outcome.TookItem;
    }

    public Outcome run(MailboxId id, UUID owner, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(now, "now");

        if (lock.isLocked()) {
            return new Outcome.HouseIsLocked();
        }
        Optional<MailboxEntry> found = mailbox.byId(id);
        if (found.isEmpty()) {
            return new Outcome.Gone();
        }
        MailboxEntry row = found.get();
        if (!row.owner().equals(owner)) {
            return new Outcome.NotYours();
        }
        if (!row.state().isVisible()) {
            return new Outcome.Gone();
        }
        return row.money() == null ? takeTheItem(row, owner, now) : takeTheMoney(row, owner, now);
    }

    private Outcome takeTheItem(MailboxEntry row, UUID owner, Instant now) {
        Optional<byte[]> itemData = mailbox.itemDataOf(row.id());
        if (itemData.isEmpty()) {
            return new Outcome.Gone();
        }
        if (!mailbox.claim(row.id(), now)) {
            return new Outcome.Gone();
        }
        if (!delivery.give(owner, itemData.get(), row.units())) {
            mailbox.unclaim(row.id(), now);
            return new Outcome.NoRoom(row.units());
        }
        return new Outcome.TookItem(row, row.units());
    }

    private Outcome takeTheMoney(MailboxEntry row, UUID owner, Instant now) {
        Money amount = Objects.requireNonNull(row.money(), "money");
        Optional<Currency> ready = currencies.byId(amount.currency());
        if (ready.isEmpty()) {
            return new Outcome.CurrencyNotReady(amount.currency());
        }
        if (!mailbox.claim(row.id(), now)) {
            return new Outcome.Gone();
        }
        if (!ready.get().give(owner, amount)) {
            mailbox.unclaim(row.id(), now);
            return new Outcome.CouldNotPay(amount);
        }
        return new Outcome.TookMoney(row, amount);
    }
}
