package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.TransactionLog;
import com.uxplima.auction.domain.MailboxEntry;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.TransactionKind;
import com.uxplima.uxmlib.condition.currency.Money;

public final class LoggingMailbox implements Mailbox {

    private final Mailbox mailbox;
    private final TransactionLog log;

    public LoggingMailbox(Mailbox mailbox, TransactionLog log) {
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public MailboxEntry putMoney(UUID owner, Money amount, MailboxReason reason, Instant now) {
        MailboxEntry row = mailbox.putMoney(owner, amount, reason, now);
        log.money(TransactionKind.MONEY_WAITING, owner, row.id().toString(), reason, amount, now);
        return row;
    }

    @Override
    public MailboxEntry putItem(UUID owner, byte[] itemData, int units, MailboxReason reason, Instant now) {
        MailboxEntry row = mailbox.putItem(owner, itemData, units, reason, now);
        log.item(TransactionKind.ITEM_WAITING, owner, row.id().toString(), reason, units, itemData, now);
        return row;
    }

    @Override
    public List<MailboxEntry> visibleOf(UUID owner) {
        return mailbox.visibleOf(owner);
    }

    @Override
    public int countVisibleOf(UUID owner) {
        return mailbox.countVisibleOf(owner);
    }

    @Override
    public Optional<MailboxEntry> byId(MailboxId id) {
        return mailbox.byId(id);
    }

    @Override
    public Optional<byte[]> itemDataOf(MailboxId id) {
        return mailbox.itemDataOf(id);
    }

    @Override
    public Map<MailboxId, byte[]> itemDataOf(Collection<MailboxId> ids) {
        return mailbox.itemDataOf(ids);
    }

    @Override
    public boolean claim(MailboxId id, Instant now) {
        if (!mailbox.claim(id, now)) {
            return false;
        }
        write(TransactionKind.TAKEN, id, now);
        return true;
    }

    @Override
    public void unclaim(MailboxId id, Instant now) {
        mailbox.unclaim(id, now);
        write(TransactionKind.PUT_BACK, id, now);
    }

    private void write(TransactionKind kind, MailboxId id, Instant now) {
        Optional<MailboxEntry> found = mailbox.byId(id);
        if (found.isEmpty()) {
            return;
        }
        MailboxEntry row = found.get();
        if (!row.holdsAnItem()) {
            log.money(
                    kind,
                    row.owner(),
                    row.id().toString(),
                    row.reason(),
                    row.amount().orElseThrow(),
                    now);
            return;
        }
        Optional<byte[]> item = mailbox.itemDataOf(id);
        if (item.isPresent()) {
            log.item(kind, row.owner(), row.id().toString(), row.reason(), row.units(), item.get(), now);
        }
    }
}
