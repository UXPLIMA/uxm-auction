package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.OrderState;
import com.uxplima.uxmlib.condition.currency.Money;

public interface OrderBook {

    void insert(BuyOrder order, EscrowId escrow);

    Optional<BuyOrder> byId(OrderId id);

    Optional<EscrowId> escrowOf(OrderId id);

    void moveEscrow(OrderId id, EscrowId escrow);

    List<BuyOrder> openOf(UUID buyer);

    int countOpenOf(UUID buyer);

    List<BuyOrder> matching(ListedItem item, Money listedPrice, int limit);

    sealed interface Filled {

        record Taken(BuyOrder order, int units, Optional<MailboxId> delivery) implements Filled {}

        record Gone() implements Filled {}

        record NotEnough(int left) implements Filled {}
    }

    Filled take(OrderId id, int units, Instant now);

    Filled fill(OrderId id, int units, byte[] itemData, Instant now);

    sealed interface Closed {

        record Taken(BuyOrder order, int refunded) implements Closed {}

        record Gone() implements Closed {}
    }

    Closed close(OrderId id, OrderState into, String by, Instant now);

    List<BuyOrder> expiredAt(Instant now, int limit);
}
