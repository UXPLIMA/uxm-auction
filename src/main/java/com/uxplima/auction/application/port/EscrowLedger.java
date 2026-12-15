package com.uxplima.auction.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.EscrowId;
import com.uxplima.auction.domain.EscrowPurpose;
import com.uxplima.uxmlib.condition.currency.Money;

public interface EscrowLedger {

    Escrow hold(UUID owner, Money amount, EscrowPurpose purpose, String reference, Instant now);

    Optional<Escrow> byId(EscrowId id);

    boolean release(EscrowId id, Instant now);

    boolean payOut(EscrowId id, UUID payee, Instant now);

    sealed interface Paid {

        record Whole() implements Paid {}

        record Part(Escrow rest) implements Paid {}

        record Gone() implements Paid {}
    }

    Paid payPart(EscrowId id, UUID payee, Money part, Instant now);

    List<Escrow> heldOf(UUID owner);

    List<Escrow> heldFor(String reference);
}
