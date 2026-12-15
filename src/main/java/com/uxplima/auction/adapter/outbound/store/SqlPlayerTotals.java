package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.PlayerTotals;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlPlayerTotals implements PlayerTotals {

    private static final int TRIES = 5;

    private final Sql sql;
    private final Tables tables;

    public SqlPlayerTotals(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public void sold(UUID seller, Money earned, Instant now) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(earned, "earned");
        Objects.requireNonNull(now, "now");

        for (int tries = 0; tries < TRIES; tries++) {
            Optional<Held> held = read(seller, earned.currency());
            boolean written = held.isEmpty() ? insert(seller, earned, now) : add(seller, held.get(), earned, now);
            if (written) {
                return;
            }
        }
    }

    @Override
    public Totals of(UUID player) {
        Objects.requireNonNull(player, "player");

        String query = "SELECT currency, sales, earned FROM " + tables.playerTotal() + " WHERE uuid = ?";
        Map<CurrencyId, Money> earned = new HashMap<>();
        long sales = 0;
        for (Held held : sql.query(query, bind -> bind.setString(1, player.toString()), row -> {
            CurrencyId currency = new CurrencyId(row.getString("currency"));
            return new Held(row.getLong("sales"), new Money(currency, new BigDecimal(row.getString("earned"))));
        })) {
            sales += held.sales();
            earned.put(held.earned().currency(), held.earned());
        }
        return sales == 0 && earned.isEmpty() ? Totals.nothing() : new Totals(sales, earned);
    }

    private Optional<Held> read(UUID seller, CurrencyId currency) {
        String query = "SELECT sales, earned FROM " + tables.playerTotal() + " WHERE uuid = ? AND currency = ?";
        return sql.queryFirst(
                query,
                bind -> {
                    bind.setString(1, seller.toString());
                    bind.setString(2, currency.value());
                },
                row -> new Held(row.getLong("sales"), new Money(currency, new BigDecimal(row.getString("earned")))));
    }

    private boolean insert(UUID seller, Money earned, Instant now) {
        String statement = "INSERT INTO " + tables.playerTotal()
                + " (uuid, currency, sales, earned, changed_at) VALUES (?, ?, ?, ?, ?)";
        try {
            return sql.update(statement, bind -> {
                        bind.setString(1, seller.toString());
                        bind.setString(2, earned.currency().value());
                        bind.setLong(3, 1);
                        bind.setString(4, earned.amount().toPlainString());
                        bind.setLong(5, now.toEpochMilli());
                    })
                    == 1;
        } catch (RuntimeException refused) {
            return false;
        }
    }

    private boolean add(UUID seller, Held held, Money earned, Instant now) {
        Money total = held.earned().plus(earned);
        String statement = "UPDATE " + tables.playerTotal()
                + " SET sales = ?, earned = ?, changed_at = ? WHERE uuid = ? AND currency = ? AND earned = ?";
        return sql.update(statement, bind -> {
                    bind.setLong(1, held.sales() + 1);
                    bind.setString(2, total.amount().toPlainString());
                    bind.setLong(3, now.toEpochMilli());
                    bind.setString(4, seller.toString());
                    bind.setString(5, earned.currency().value());
                    bind.setString(6, held.earned().amount().toPlainString());
                })
                == 1;
    }

    private record Held(long sales, Money earned) {}
}
