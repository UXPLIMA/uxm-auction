package com.uxplima.auction.adapter.inbound.listener;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class Questions {

    private final Map<UUID, Asked> open = new ConcurrentHashMap<>();
    private final String stopWord;

    public Questions(String stopWord) {
        this.stopWord = Objects.requireNonNull(stopWord, "stopWord").trim();
    }

    private record Asked(Consumer<String> answer, TaskHandle deadline) {}

    public void ask(UUID who, Consumer<String> answer, TaskHandle deadline) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(answer, "answer");
        Objects.requireNonNull(deadline, "deadline");
        forget(who);
        open.put(who, new Asked(answer, deadline));
    }

    public Optional<Consumer<String>> take(UUID who) {
        Objects.requireNonNull(who, "who");
        Asked asked = open.remove(who);
        if (asked == null) {
            return Optional.empty();
        }
        asked.deadline().cancel();
        return Optional.of(asked.answer());
    }

    public boolean forget(UUID who) {
        return take(who).isPresent();
    }

    public boolean waitingFor(UUID who) {
        Objects.requireNonNull(who, "who");
        return open.containsKey(who);
    }

    public boolean stops(String written) {
        Objects.requireNonNull(written, "written");
        return written.trim().toLowerCase(Locale.ROOT).equals(stopWord.toLowerCase(Locale.ROOT));
    }

    public String stopWord() {
        return stopWord;
    }
}
