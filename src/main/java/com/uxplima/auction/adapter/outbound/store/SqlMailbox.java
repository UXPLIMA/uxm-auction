package com.uxplima.auction.adapter.outbound.store;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.domain.MailboxEntry;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MailboxReason;
import com.uxplima.auction.domain.MailboxState;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import org.jspecify.annotations.Nullable;

public final class SqlMailbox implements Mailbox {

    private static final String COLUMNS = "id, owner, state, reason, units, currency, amount, created_at, claimed_at";

    private final Sql sql;
    private final Tables tables;

    public SqlMailbox(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public MailboxEntry putMoney(UUID owner, Money amount, MailboxReason reason, Instant now) {
        Objects.requireNonNull(amount, "amount");
        MailboxEntry row = new MailboxEntry(
                MailboxId.random(), owner(owner), MailboxState.WAITING, reason(reason), 0, amount, now(now), null);
        insert(row, null);
        return row;
    }

    @Override
    public MailboxEntry putItem(UUID owner, byte[] itemData, int units, MailboxReason reason, Instant now) {
        Objects.requireNonNull(itemData, "itemData");
        if (units < 1) {
            throw new IllegalArgumentException("units must be at least 1, got: " + units);
        }
        MailboxEntry row = new MailboxEntry(
                MailboxId.random(), owner(owner), MailboxState.WAITING, reason(reason), units, null, now(now), null);
        insert(row, itemData);
        return row;
    }

    @Override
    public List<MailboxEntry> visibleOf(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return sql.query(
                "SELECT " + COLUMNS + " FROM " + tables.mailbox() + " WHERE owner = ? AND state = ?"
                        + " ORDER BY created_at",
                bind -> {
                    bind.setString(1, owner.toString());
                    bind.setString(2, MailboxState.WAITING.name());
                },
                SqlMailbox::read);
    }

    @Override
    public int countVisibleOf(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        return sql.queryFirst(
                        "SELECT COUNT(*) AS total FROM " + tables.mailbox() + " WHERE owner = ? AND state = ?",
                        bind -> {
                            bind.setString(1, owner.toString());
                            bind.setString(2, MailboxState.WAITING.name());
                        },
                        row -> row.getInt("total"))
                .orElse(0);
    }

    @Override
    public Optional<MailboxEntry> byId(MailboxId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                "SELECT " + COLUMNS + " FROM " + tables.mailbox() + " WHERE id = ?",
                bind -> bind.setString(1, id.toString()),
                SqlMailbox::read);
    }

    @Override
    public Optional<byte[]> itemDataOf(MailboxId id) {
        Objects.requireNonNull(id, "id");
        return sql.queryFirst(
                        "SELECT item_data FROM " + tables.mailbox() + " WHERE id = ?",
                        bind -> bind.setString(1, id.toString()),
                        row -> Optional.ofNullable(row.getBytes("item_data")))
                .flatMap(found -> found);
    }

    @Override
    public Map<MailboxId, byte[]> itemDataOf(Collection<MailboxId> ids) {
        Objects.requireNonNull(ids, "ids");
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<MailboxId> asked = List.copyOf(ids);
        StringBuilder marks = new StringBuilder();
        for (int at = 0; at < asked.size(); at++) {
            marks.append(at == 0 ? "?" : ", ?");
        }
        Map<MailboxId, byte[]> found = new LinkedHashMap<>();
        for (Optional<Map.Entry<MailboxId, byte[]>> row : sql.query(
                "SELECT id, item_data FROM " + tables.mailbox() + " WHERE id IN (" + marks + ")",
                bind -> {
                    for (int at = 0; at < asked.size(); at++) {
                        bind.setString(at + 1, asked.get(at).toString());
                    }
                },
                line -> {
                    byte[] data = line.getBytes("item_data");
                    return data == null
                            ? Optional.<Map.Entry<MailboxId, byte[]>>empty()
                            : Optional.of(Map.entry(MailboxId.parse(line.getString("id")), data));
                })) {
            row.ifPresent(entry -> found.put(entry.getKey(), entry.getValue()));
        }
        return found;
    }

    @Override
    public boolean claim(MailboxId id, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");
        int changed = sql.update(
                "UPDATE " + tables.mailbox() + " SET state = ?, claimed_at = ? WHERE id = ? AND state = ?", bind -> {
                    bind.setString(1, MailboxState.CLAIMED.name());
                    bind.setLong(2, now.toEpochMilli());
                    bind.setString(3, id.toString());
                    bind.setString(4, MailboxState.WAITING.name());
                });
        return changed == 1;
    }

    @Override
    public void unclaim(MailboxId id, Instant now) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");
        sql.update(
                "UPDATE " + tables.mailbox() + " SET state = ?, claimed_at = NULL WHERE id = ? AND state = ?", bind -> {
                    bind.setString(1, MailboxState.WAITING.name());
                    bind.setString(2, id.toString());
                    bind.setString(3, MailboxState.CLAIMED.name());
                });
    }

    private void insert(MailboxEntry row, byte @Nullable [] itemData) {
        sql.update(
                "INSERT INTO " + tables.mailbox()
                        + " (id, item_data, owner, state, reason, units, currency, amount, created_at, claimed_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                bind -> {
                    bind.setString(1, row.id().toString());
                    bind.setBytes(2, itemData);
                    bind.setString(3, row.owner().toString());
                    bind.setString(4, row.state().name());
                    bind.setString(5, row.reason().name());
                    bind.setInt(6, row.units());
                    bind.setString(
                            7,
                            row.amount().map(money -> money.currency().value()).orElse(null));
                    bind.setString(
                            8,
                            row.amount()
                                    .map(money -> money.amount().toPlainString())
                                    .orElse(null));
                    bind.setLong(9, row.createdAt().toEpochMilli());
                    bind.setObject(10, null);
                });
    }

    private static UUID owner(UUID owner) {
        return Objects.requireNonNull(owner, "owner");
    }

    private static MailboxReason reason(MailboxReason reason) {
        return Objects.requireNonNull(reason, "reason");
    }

    private static Instant now(Instant now) {
        return Objects.requireNonNull(now, "now");
    }

    private static MailboxEntry read(ResultSet row) throws SQLException {
        String currency = row.getString("currency");
        String amount = row.getString("amount");
        long claimedAt = row.getLong("claimed_at");
        boolean unclaimed = row.wasNull();
        return new MailboxEntry(
                MailboxId.parse(row.getString("id")),
                UUID.fromString(row.getString("owner")),
                MailboxState.valueOf(row.getString("state")),
                MailboxReason.valueOf(row.getString("reason")),
                row.getInt("units"),
                currency == null || amount == null ? null : new Money(new CurrencyId(currency), new BigDecimal(amount)),
                Instant.ofEpochMilli(row.getLong("created_at")),
                unclaimed ? null : Instant.ofEpochMilli(claimedAt));
    }
}
