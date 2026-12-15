package com.uxplima.auction.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import org.junit.jupiter.api.Test;

class ListingTest {

    private static final CurrencyId COINS = new CurrencyId("coins");
    private static final Instant NOW = Instant.parse("2026-10-28T12:00:00Z");
    private static final UUID SELLER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final ItemFingerprint PLAIN = new ItemFingerprint("a".repeat(64));
    private static final ItemFingerprint SHARP = new ItemFingerprint("b".repeat(64));
    private static final ItemFingerprint SHARP_NAMED = new ItemFingerprint("c".repeat(64));

    static ListedItem item(ItemIdentity identity) {
        return new ListedItem(identity, "Diamond Sword", "", new CategoryId("weapons"));
    }

    static Listing listing(ListingKind kind, int amount, boolean retail) {
        return new Listing(
                ListingId.random(),
                kind,
                new Seller.Player(SELLER, "Steve"),
                item(new ItemIdentity("DIAMOND_SWORD", SHARP, SHARP_NAMED)),
                Money.of(COINS, "4"),
                amount,
                amount,
                retail,
                ListingState.ACTIVE,
                NOW,
                NOW.plus(Duration.ofDays(1)));
    }

    @Test
    void aRetailListingSellsAnyPartOfItsStack() {
        Listing stack = listing(ListingKind.FIXED_PRICE, 16, true);

        assertThat(stack.purchasableUnits(5)).isEqualTo(5);
        assertThat(stack.purchasableUnits(40)).isEqualTo(16);
        assertThat(stack.priceOf(5)).isEqualTo(Money.of(COINS, "20"));
    }

    @Test
    void aWholeListingSellsOnlyAllAtOnce() {
        Listing stack = listing(ListingKind.FIXED_PRICE, 16, false);

        assertThat(stack.purchasableUnits(5)).isZero();
        assertThat(stack.purchasableUnits(16)).isEqualTo(16);
        assertThat(stack.priceOfRest()).isEqualTo(Money.of(COINS, "64"));
    }

    @Test
    void sellingTheLastUnitMarksItSold() {
        Listing stack = listing(ListingKind.FIXED_PRICE, 3, true).less(2);

        assertThat(stack.remaining()).isEqualTo(1);
        assertThat(stack.state()).isEqualTo(ListingState.ACTIVE);
        Listing gone = stack.less(1);
        assertThat(gone.isSoldOut()).isTrue();
        assertThat(gone.state()).isEqualTo(ListingState.SOLD);
        assertThat(gone.purchasableUnits(1)).isZero();
        assertThatThrownBy(() -> gone.less(1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aListingExpiresAtItsEndInstant() {
        Listing stack = listing(ListingKind.FIXED_PRICE, 1, false);

        assertThat(stack.isExpiredAt(NOW.plus(Duration.ofHours(23)))).isFalse();
        assertThat(stack.isExpiredAt(NOW.plus(Duration.ofDays(1)))).isTrue();
    }

    @Test
    void aBiddingListingCannotBeSoldInParts() {
        assertThatThrownBy(() -> listing(ListingKind.BIDDING, 4, true)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aBidIsBeatenOnlyByTheStepAboveIt() {
        Bid standing = new Bid(
                BidId.random(),
                ListingId.random(),
                SELLER,
                "Alex",
                Money.of(COINS, "100"),
                EscrowId.random(),
                BidState.LEADING,
                NOW);
        Money step = Money.of(COINS, "5");

        assertThat(standing.isBeatenBy(Money.of(COINS, "104.99"), step)).isFalse();
        assertThat(standing.isBeatenBy(Money.of(COINS, "105"), step)).isTrue();
        assertThat(standing.isBeatenBy(Money.of(new CurrencyId("gems"), "500"), step))
                .isFalse();
    }

    @Test
    void aBuyOrderMatchesByItsStrictnessAndPrice() {
        ItemIdentity wanted = new ItemIdentity("DIAMOND_SWORD", SHARP, PLAIN);
        BuyOrder order = new BuyOrder(
                OrderId.random(),
                SELLER,
                "Alex",
                wanted,
                MatchStrictness.ENCHANTED,
                Money.of(COINS, "5"),
                10,
                10,
                true,
                OrderState.OPEN,
                NOW,
                NOW.plus(Duration.ofDays(7)));
        ListedItem listed = item(new ItemIdentity("DIAMOND_SWORD", SHARP, SHARP_NAMED));

        assertThat(order.matches(listed, Money.of(COINS, "4"))).isTrue();
        assertThat(order.matches(listed, Money.of(COINS, "6"))).isFalse();
        assertThat(order.matches(item(new ItemIdentity("DIAMOND_SWORD", PLAIN, PLAIN)), Money.of(COINS, "4")))
                .isFalse();
        assertThat(order.escrowLeft()).isEqualTo(Money.of(COINS, "50"));
        assertThat(order.fillableWith(25)).isEqualTo(10);
        assertThat(order.less(10).state()).isEqualTo(OrderState.FILLED);
    }

    @Test
    void anEndedListingCannotComeBack() {
        assertThat(ListingState.ACTIVE.canMoveTo(ListingState.SOLD)).isTrue();
        assertThat(ListingState.SOLD.canMoveTo(ListingState.CANCELLED)).isFalse();
        assertThat(ListingState.EXPIRED.canMoveTo(ListingState.ACTIVE)).isFalse();
        assertThat(OrderState.OPEN.isTerminal()).isFalse();
    }
}
