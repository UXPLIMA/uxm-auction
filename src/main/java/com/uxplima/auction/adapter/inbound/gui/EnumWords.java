package com.uxplima.auction.adapter.inbound.gui;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.auction.application.message.Keys;
import com.uxplima.auction.application.port.Shelf;
import com.uxplima.auction.domain.BidState;
import com.uxplima.auction.domain.EscrowPurpose;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.TransactionKind;

public final class EnumWords {

    static final Set<String> WORDED = Set.of("kind", "match", "reason", "scope", "sort");

    private EnumWords() {}

    public static Keys of(ListingKind kind) {
        return switch (Objects.requireNonNull(kind, "kind")) {
            case FIXED_PRICE -> Keys.WORD_KIND_FIXED_PRICE;
            case BIDDING -> Keys.WORD_KIND_BIDDING;
        };
    }

    public static Keys of(MatchStrictness match) {
        return switch (Objects.requireNonNull(match, "match")) {
            case MATERIAL -> Keys.WORD_MATCH_MATERIAL;
            case ENCHANTED -> Keys.WORD_MATCH_ENCHANTED;
            case EXACT -> Keys.WORD_MATCH_EXACT;
        };
    }

    public static Keys of(MailboxReason reason) {
        return switch (Objects.requireNonNull(reason, "reason")) {
            case SALE -> Keys.WORD_REASON_SALE;
            case EARNINGS -> Keys.WORD_REASON_EARNINGS;
            case LISTING_EXPIRED -> Keys.WORD_REASON_LISTING_EXPIRED;
            case LISTING_CANCELLED -> Keys.WORD_REASON_LISTING_CANCELLED;
            case LISTING_REMOVED -> Keys.WORD_REASON_LISTING_REMOVED;
            case ORDER_FILLED -> Keys.WORD_REASON_ORDER_FILLED;
            case ORDER_REFUND -> Keys.WORD_REASON_ORDER_REFUND;
            case BID_REFUND -> Keys.WORD_REASON_BID_REFUND;
            case LISTING_FAILED -> Keys.WORD_REASON_LISTING_FAILED;
            case ADMIN_RETURN -> Keys.WORD_REASON_ADMIN_RETURN;
        };
    }

    public static Keys of(Shelf.Sort sort) {
        return switch (Objects.requireNonNull(sort, "sort")) {
            case NEWEST -> Keys.WORD_SORT_NEWEST;
            case OLDEST -> Keys.WORD_SORT_OLDEST;
            case PRICE_LOW -> Keys.WORD_SORT_PRICE_LOW;
            case PRICE_HIGH -> Keys.WORD_SORT_PRICE_HIGH;
            case ENDING_SOON -> Keys.WORD_SORT_ENDING_SOON;
        };
    }

    public static Keys of(ListingState state) {
        return switch (Objects.requireNonNull(state, "state")) {
            case ACTIVE -> Keys.WORD_STATE_ACTIVE;
            case SOLD -> Keys.WORD_STATE_SOLD;
            case EXPIRED -> Keys.WORD_STATE_EXPIRED;
            case CANCELLED -> Keys.WORD_STATE_CANCELLED;
            case REMOVED -> Keys.WORD_STATE_REMOVED;
        };
    }

    public static Keys of(BidState state) {
        return switch (Objects.requireNonNull(state, "state")) {
            case LEADING -> Keys.WORD_BID_LEADING;
            case REFUNDED -> Keys.WORD_BID_REFUNDED;
            case WON -> Keys.WORD_BID_WON;
        };
    }

    public static Keys of(EscrowPurpose purpose) {
        return switch (Objects.requireNonNull(purpose, "purpose")) {
            case BID -> Keys.WORD_PURPOSE_BID;
            case BUY_ORDER -> Keys.WORD_PURPOSE_BUY_ORDER;
        };
    }

    public static Keys of(TransactionKind kind) {
        return switch (Objects.requireNonNull(kind, "kind")) {
            case ITEM_WAITING -> Keys.WORD_TRANSACTION_ITEM_WAITING;
            case MONEY_WAITING -> Keys.WORD_TRANSACTION_MONEY_WAITING;
            case MONEY_PAID -> Keys.WORD_TRANSACTION_MONEY_PAID;
            case TAKEN -> Keys.WORD_TRANSACTION_TAKEN;
            case PUT_BACK -> Keys.WORD_TRANSACTION_PUT_BACK;
            case RESTORED -> Keys.WORD_TRANSACTION_RESTORED;
        };
    }

    static Optional<Keys> forToken(String name, String token) {
        String value = token.strip().replace(' ', '_').toUpperCase(Locale.ROOT);
        try {
            return switch (name) {
                case "kind" -> Optional.of(kindOf(value));
                case "match" -> Optional.of(of(MatchStrictness.valueOf(value)));
                case "reason" -> Optional.of(of(MailboxReason.valueOf(value)));
                case "sort" -> Optional.of(of(Shelf.Sort.valueOf(value)));
                case "scope" -> value.isEmpty() ? Optional.of(Keys.MENU_ADMIN_LOG_WHOLE_HOUSE) : Optional.empty();
                default -> Optional.empty();
            };
        } catch (IllegalArgumentException notOneOfItsValues) {
            return Optional.empty();
        }
    }

    private static Keys kindOf(String value) {
        for (ListingKind kind : ListingKind.values()) {
            if (kind.name().equals(value)) {
                return of(kind);
            }
        }
        return of(TransactionKind.valueOf(value));
    }
}
