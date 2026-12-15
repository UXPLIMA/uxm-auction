package com.uxplima.auction.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.TransactionLog;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.Transaction;
import com.uxplima.auction.domain.TransactionId;
import com.uxplima.auction.domain.TransactionKind;

public final class RestoreItem {

    private final TransactionLog log;
    private final Mailbox mailbox;

    public RestoreItem(TransactionLog log, Mailbox mailbox) {
        this.log = Objects.requireNonNull(log, "log");
        this.mailbox = Objects.requireNonNull(mailbox, "mailbox");
    }

    public sealed interface Restored {

        record Back(Transaction line) implements Restored {}

        record Gone() implements Restored {}

        record NotAnItem() implements Restored {}

        record Already(Instant when) implements Restored {}

        record StillHere() implements Restored {}
    }

    public Restored run(TransactionId id, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");

        Optional<Transaction> found = log.byId(id);
        if (found.isEmpty()) {
            return new Restored.Gone();
        }
        Transaction line = found.get();
        if (!line.holdsAnItem()) {
            return new Restored.NotAnItem();
        }
        if (line.kind() != TransactionKind.TAKEN) {
            return new Restored.StillHere();
        }
        if (!log.markRestored(id, now)) {
            return new Restored.Already(
                    log.byId(id).flatMap(Transaction::restoredOn).orElse(now));
        }
        Optional<byte[]> item = log.itemDataOf(id);
        if (item.isEmpty()) {
            return new Restored.Gone();
        }
        mailbox.putItem(line.actor(), item.get(), line.units(), MailboxReason.ADMIN_RETURN, now);
        log.item(
                TransactionKind.RESTORED,
                line.actor(),
                line.id().toString(),
                line.reason(),
                line.units(),
                item.get(),
                now);
        return new Restored.Back(line);
    }
}
