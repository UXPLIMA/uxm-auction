package com.uxplima.auction.adapter.inbound.answer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.auction.application.message.Keys;

public record Answer(Keys key, Map<String, String> values, Optional<Moment> moment) {

    public Answer {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(moment, "moment");
        values = Map.copyOf(Objects.requireNonNull(values, "values"));
    }

    public static Answer of(Keys key) {
        return new Answer(key, Map.of(), Optional.empty());
    }

    public static Answer at(Moment moment, Keys key) {
        return new Answer(key, Map.of(), Optional.of(moment));
    }

    public Answer with(String name, String value) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        Map<String, String> grown = new LinkedHashMap<>(values);
        grown.put(name, value);
        return new Answer(key, grown, moment);
    }

    public Answer with(String name, int value) {
        return with(name, String.valueOf(value));
    }
}
