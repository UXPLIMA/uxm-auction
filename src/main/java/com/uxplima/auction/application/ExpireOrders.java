package com.uxplima.auction.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.domain.BuyOrder;

public final class ExpireOrders {

    private final OrderBook orders;
    private final CancelBuyOrder ending;
    private final HouseLock lock;
    private final HouseRules rules;

    public ExpireOrders(OrderBook orders, CancelBuyOrder ending, HouseLock lock, HouseRules rules) {
        this.orders = Objects.requireNonNull(orders, "orders");
        this.ending = Objects.requireNonNull(ending, "ending");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public record Swept(int ended) {}

    public Swept run(Instant now) {
        Objects.requireNonNull(now, "now");
        if (lock.isLocked()) {
            return new Swept(0);
        }
        List<BuyOrder> due = orders.expiredAt(now, rules.expiryBatchSize());
        int ended = 0;
        for (BuyOrder order : due) {
            if (ending.expire(order.id(), now) instanceof CancelBuyOrder.Outcome.Cancelled) {
                ended++;
            }
        }
        return new Swept(ended);
    }
}
