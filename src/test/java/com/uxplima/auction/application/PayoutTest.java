package com.uxplima.auction.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.PlayerTotals;
import com.uxplima.auction.application.port.TransactionLog;
import com.uxplima.auction.domain.MailboxEntry;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.Transaction;
import com.uxplima.auction.domain.TransactionId;
import com.uxplima.auction.domain.TransactionKind;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import org.junit.jupiter.api.Test;

class PayoutTest {

    private static final CurrencyId COINS = new CurrencyId("coins");
    private static final UUID SELLER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant NOW = Instant.parse("2026-10-28T12:00:00Z");

    private final List<Money> paid = new ArrayList<>();
    private final List<Money> sold = new ArrayList<>();

    @Test
    void theSellerGetsThePriceLessTheTax() {
        Payout payout = payout(flatSaleTax("2"));

        assertThat(payout.toSeller(SELLER, Money.of(COINS, "10"), "ref", NOW)).isEqualTo(Money.of(COINS, "8"));
        assertThat(paid).containsExactly(Money.of(COINS, "8"));
    }

    @Test
    void aTaxLargerThanThePriceLeavesTheSellerNothingInsteadOfFailing() {
        Payout payout = payout(flatSaleTax("5"));

        assertThat(payout.toSeller(SELLER, Money.of(COINS, "2"), "ref", NOW)).isEqualTo(Money.zero(COINS));
        assertThat(payout.intoMailbox(SELLER, Money.of(COINS, "2"), NOW)).isEqualTo(Money.zero(COINS));
        assertThat(paid).isEmpty();
        assertThat(sold).containsExactly(Money.zero(COINS), Money.zero(COINS));
    }

    private Payout payout(FeeSchedule fees) {
        Currency coins = new Currency() {
            @Override
            public CurrencyId id() {
                return COINS;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public boolean paysOffline() {
                return true;
            }

            @Override
            public boolean isWhole() {
                return false;
            }

            @Override
            public Money balanceOf(UUID player) {
                return Money.zero(COINS);
            }

            @Override
            public boolean take(UUID player, Money amount) {
                return true;
            }

            @Override
            public boolean give(UUID player, Money amount) {
                paid.add(amount);
                return true;
            }
        };
        Currencies currencies = new Currencies() {
            @Override
            public Optional<Currency> byId(CurrencyId id) {
                return id.equals(COINS) ? Optional.of(coins) : Optional.empty();
            }

            @Override
            public List<Currency> ready() {
                return List.of(coins);
            }

            @Override
            public Currency preferred() {
                return coins;
            }
        };
        return new Payout(currencies, fees, new NoMailbox(), new RecordingTotals(), new NoLog());
    }

    private static FeeSchedule flatSaleTax(String amount) {
        FeeSchedule free = FeeSchedule.free();
        return new FeeSchedule() {
            @Override
            public Money listingFee(UUID seller, Money price) {
                return free.listingFee(seller, price);
            }

            @Override
            public Money repriceFee(UUID seller, Money price) {
                return free.repriceFee(seller, price);
            }

            @Override
            public Money saleTax(UUID seller, Money price) {
                return Money.of(price.currency(), amount);
            }

            @Override
            public Money purchaseTax(UUID buyer, Money price) {
                return free.purchaseTax(buyer, price);
            }
        };
    }

    private final class RecordingTotals implements PlayerTotals {
        @Override
        public void sold(UUID seller, Money earned, Instant now) {
            sold.add(earned);
        }

        @Override
        public Totals of(UUID player) {
            return Totals.nothing();
        }
    }

    private final class NoMailbox implements Mailbox {
        @Override
        public MailboxEntry putMoney(UUID owner, Money amount, MailboxReason reason, Instant now) {
            paid.add(amount);
            throw new UnsupportedOperationException("the mailbox is not part of this test");
        }

        @Override
        public MailboxEntry putItem(UUID owner, byte[] itemData, int units, MailboxReason reason, Instant now) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<MailboxEntry> visibleOf(UUID owner) {
            return List.of();
        }

        @Override
        public int countVisibleOf(UUID owner) {
            return 0;
        }

        @Override
        public Optional<MailboxEntry> byId(MailboxId id) {
            return Optional.empty();
        }

        @Override
        public Optional<byte[]> itemDataOf(MailboxId id) {
            return Optional.empty();
        }

        @Override
        public Map<MailboxId, byte[]> itemDataOf(Collection<MailboxId> ids) {
            return Map.of();
        }

        @Override
        public boolean claim(MailboxId id, Instant now) {
            return false;
        }

        @Override
        public void unclaim(MailboxId id, Instant now) {}
    }

    private static final class NoLog implements TransactionLog {
        @Override
        public Transaction item(
                TransactionKind kind,
                UUID actor,
                String reference,
                MailboxReason reason,
                int units,
                byte[] itemData,
                Instant now) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Transaction money(
                TransactionKind kind, UUID actor, String reference, MailboxReason reason, Money amount, Instant now) {
            return new Transaction(TransactionId.random(), kind, actor, reference, reason, 0, amount, now, null);
        }

        @Override
        public List<Transaction> recent(int limit) {
            return List.of();
        }

        @Override
        public List<Transaction> of(UUID actor, int limit) {
            return List.of();
        }

        @Override
        public Optional<Transaction> byId(TransactionId id) {
            return Optional.empty();
        }

        @Override
        public Optional<byte[]> itemDataOf(TransactionId id) {
            return Optional.empty();
        }

        @Override
        public boolean markRestored(TransactionId id, Instant now) {
            return true;
        }
    }
}
