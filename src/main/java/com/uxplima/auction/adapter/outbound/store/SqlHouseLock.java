package com.uxplima.auction.adapter.outbound.store;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.auction.application.port.HouseBus;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import org.jspecify.annotations.Nullable;

public final class SqlHouseLock implements HouseLock {

    private static final String DOOR = "locked";
    private static final String OPEN = "";

    private final Sql sql;
    private final Tables tables;
    private final HouseBus bus;

    private volatile @Nullable String by;

    public SqlHouseLock(Database database, Tables tables, HouseBus bus, boolean lockedAtStart) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
        this.bus = Objects.requireNonNull(bus, "bus");
        Optional<String> written = read();
        if (written.isEmpty() && lockedAtStart) {
            write("config.conf", Instant.now());
            this.by = "config.conf";
        } else {
            this.by = written.filter(who -> !who.isEmpty()).orElse(null);
        }
        bus.subscribe(this::apply);
    }

    @Override
    public boolean isLocked() {
        return by != null;
    }

    @Override
    public Optional<String> lockedBy() {
        return Optional.ofNullable(by);
    }

    @Override
    public void lock(String who, Instant now) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(now, "now");
        write(who, now);
        this.by = who;
        bus.publish(new HouseBus.Message.HouseLocked(true, who));
    }

    @Override
    public void unlock() {
        write(OPEN, Instant.now());
        this.by = null;
        bus.publish(new HouseBus.Message.HouseLocked(false, OPEN));
    }

    public void refresh() {
        this.by = read().filter(who -> !who.isEmpty()).orElse(null);
    }

    private void apply(HouseBus.Message message) {
        if (message instanceof HouseBus.Message.HouseLocked door) {
            this.by = door.locked() ? door.by() : null;
        }
    }

    private Optional<String> read() {
        String query = "SELECT value FROM " + tables.state() + " WHERE name = ?";
        return sql.queryFirst(query, bind -> bind.setString(1, DOOR), row -> row.getString("value"));
    }

    private void write(String who, Instant now) {
        sql.update("DELETE FROM " + tables.state() + " WHERE name = ?", bind -> bind.setString(1, DOOR));
        sql.update("INSERT INTO " + tables.state() + " (name, value, changed_at) VALUES (?, ?, ?)", bind -> {
            bind.setString(1, DOOR);
            bind.setString(2, who);
            bind.setLong(3, now.toEpochMilli());
        });
    }
}
