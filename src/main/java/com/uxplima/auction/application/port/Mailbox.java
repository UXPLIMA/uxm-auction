package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.MailboxEntry;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.uxmlib.condition.currency.Money;

public interface Mailbox {

    MailboxEntry putMoney(UUID owner, Money amount, MailboxReason reason, Instant now);

    MailboxEntry putItem(UUID owner, byte[] itemData, int units, MailboxReason reason, Instant now);

    List<MailboxEntry> visibleOf(UUID owner);

    int countVisibleOf(UUID owner);

    Optional<MailboxEntry> byId(MailboxId id);

    Optional<byte[]> itemDataOf(MailboxId id);

    Map<MailboxId, byte[]> itemDataOf(Collection<MailboxId> ids);

    boolean claim(MailboxId id, Instant now);

    void unclaim(MailboxId id, Instant now);
}
