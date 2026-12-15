package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.Transaction;
import com.uxplima.auction.domain.TransactionId;
import com.uxplima.auction.domain.TransactionKind;
import com.uxplima.uxmlib.condition.currency.Money;

public interface TransactionLog {

    Transaction item(
            TransactionKind kind,
            UUID actor,
            String reference,
            MailboxReason reason,
            int units,
            byte[] itemData,
            Instant now);

    Transaction money(
            TransactionKind kind, UUID actor, String reference, MailboxReason reason, Money amount, Instant now);

    List<Transaction> recent(int limit);

    List<Transaction> of(UUID actor, int limit);

    Optional<Transaction> byId(TransactionId id);

    Optional<byte[]> itemDataOf(TransactionId id);

    boolean markRestored(TransactionId id, Instant now);
}
