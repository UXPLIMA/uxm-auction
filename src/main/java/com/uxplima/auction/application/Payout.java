package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.PlayerTotals;
import com.uxplima.auction.application.port.TransactionLog;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.TransactionKind;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.Money;

public final class Payout {

    private final Currencies currencies;
    private final FeeSchedule fees;
    private final Mailbox mailbox;
    private final PlayerTotals totals;
    private final TransactionLog log;

    public Payout(Currencies currencies, FeeSchedule fees, Mailbox mailbox, PlayerTotals totals, TransactionLog log) {
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.fees = Objects.requireNonNull(fees, "fees");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.totals = Objects.requireNonNull(totals, "totals");
        this.log = Objects.requireNonNull(log, "log");
    }

    public Money toSeller(UUID seller, Money gross, String reference, Instant now) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(gross, "gross");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(now, "now");

        Money earned = afterTax(seller, gross);
        if (earned.isPositive()) {
            if (paidStraight(seller, earned)) {
                log.money(TransactionKind.MONEY_PAID, seller, reference, MailboxReason.EARNINGS, earned, now);
            } else {
                mailbox.putMoney(seller, earned, MailboxReason.EARNINGS, now);
            }
        }
        totals.sold(seller, earned, now);
        return earned;
    }

    public Money intoMailbox(UUID seller, Money gross, Instant now) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(gross, "gross");
        Objects.requireNonNull(now, "now");

        Money earned = afterTax(seller, gross);
        if (currencies.byId(earned.currency()).isEmpty()) {
            return Money.zero(gross.currency());
        }
        if (earned.isPositive()) {
            mailbox.putMoney(seller, earned, MailboxReason.EARNINGS, now);
        }
        totals.sold(seller, earned, now);
        return earned;
    }

    private Money afterTax(UUID seller, Money gross) {
        Money tax = fees.saleTax(seller, gross);
        return tax.isAtLeast(gross) ? Money.zero(gross.currency()) : gross.minus(tax);
    }

    private boolean paidStraight(UUID seller, Money earned) {
        Optional<Currency> currency = currencies.byId(earned.currency());
        return currency.isPresent()
                && currency.get().paysOffline()
                && currency.get().give(seller, earned);
    }
}
