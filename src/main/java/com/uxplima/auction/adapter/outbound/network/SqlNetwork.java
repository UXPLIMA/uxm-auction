package com.uxplima.auction.adapter.outbound.network;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import com.uxplima.auction.adapter.outbound.store.Tables;
import com.uxplima.auction.application.port.HouseBus;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;
import org.jspecify.annotations.Nullable;

public final class SqlNetwork implements HouseBus {

    private static final int BATCH = 200;

    private final Sql sql;
    private final Tables tables;
    private final String serverId;
    private final Duration keepFor;
    private final List<Consumer<Message>> listeners = new CopyOnWriteArrayList<>();

    private long lastSeen;
    private @Nullable TaskHandle timer;

    public SqlNetwork(Database database, Tables tables, String serverId, Duration keepFor) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
        this.serverId = Objects.requireNonNull(serverId, "serverId");
        this.keepFor = Objects.requireNonNull(keepFor, "keepFor");
        this.lastSeen = highestId();
    }

    public void startReading(Scheduler scheduler, Duration every) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(every, "every");
        timer = scheduler.asyncTimer(every, every, handle -> poll());
    }

    @Override
    public void publish(Message message) {
        Objects.requireNonNull(message, "message");
        String statement = "INSERT INTO " + tables.message() + " (server, kind, body, written_at) VALUES (?, ?, ?, ?)";
        sql.update(statement, bind -> {
            bind.setString(1, serverId);
            bind.setString(2, Wire.kindOf(message));
            bind.setString(3, Wire.bodyOf(message));
            bind.setLong(4, Instant.now().toEpochMilli());
        });
    }

    @Override
    public void subscribe(Consumer<Message> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void poll() {
        for (Message message : unread()) {
            for (Consumer<Message> listener : listeners) {
                listener.accept(message);
            }
        }
        forget(Instant.now());
    }

    private List<Message> unread() {
        String query = "SELECT id, kind, body FROM " + tables.message()
                + " WHERE id > ? AND server <> ? ORDER BY id LIMIT " + BATCH;
        List<Row> rows = sql.query(
                query,
                bind -> {
                    bind.setLong(1, lastSeen);
                    bind.setString(2, serverId);
                },
                row -> new Row(row.getLong("id"), row.getString("kind"), row.getString("body")));
        List<Message> messages = new ArrayList<>(rows.size());
        for (Row row : rows) {
            lastSeen = Math.max(lastSeen, row.id());
            Optional<Message> message = Wire.read(row.kind(), row.body());
            message.ifPresent(messages::add);
        }
        return messages;
    }

    private void forget(Instant now) {
        String statement = "DELETE FROM " + tables.message() + " WHERE written_at <= ?";
        sql.update(statement, bind -> bind.setLong(1, now.minus(keepFor).toEpochMilli()));
    }

    private long highestId() {
        String query = "SELECT MAX(id) AS highest FROM " + tables.message();
        return sql.queryFirst(query, bind -> {}, row -> row.getLong("highest")).orElse(0L);
    }

    @Override
    public void close() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        listeners.clear();
    }

    private record Row(long id, String kind, String body) {}
}
