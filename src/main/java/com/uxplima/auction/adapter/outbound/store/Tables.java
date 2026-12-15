package com.uxplima.auction.adapter.outbound.store;

import java.util.regex.Pattern;

import com.uxplima.uxmlib.storage.sql.StorageSettings;

public record Tables(String prefix) {

    private static final Pattern ALLOWED = Pattern.compile("^[A-Za-z0-9_]{0,32}$");

    public Tables {
        if (prefix == null) {
            throw new IllegalArgumentException("prefix must not be null");
        }
        if (!ALLOWED.matcher(prefix).matches()) {
            throw new IllegalArgumentException("table prefix must match " + ALLOWED.pattern() + ", got: " + prefix);
        }
    }

    public static Tables of(StorageSettings storage) {
        return new Tables(storage.tablePrefix());
    }

    public static Tables withDefaultPrefix() {
        return new Tables("auction_");
    }

    public String listing() {
        return prefix + "listing";
    }

    public String mailbox() {
        return prefix + "mailbox";
    }

    public String sale() {
        return prefix + "sale";
    }

    public String escrow() {
        return prefix + "escrow";
    }

    public String bid() {
        return prefix + "bid";
    }

    public String order() {
        return prefix + "buy_order";
    }

    public String message() {
        return prefix + "message";
    }

    public String state() {
        return prefix + "state";
    }

    public String transaction() {
        return prefix + "transaction";
    }

    public String playerTotal() {
        return prefix + "player_total";
    }

    public String pricePoint() {
        return prefix + "price_point";
    }

    public String watch() {
        return prefix + "watch";
    }
}
