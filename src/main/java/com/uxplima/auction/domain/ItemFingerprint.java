package com.uxplima.auction.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public record ItemFingerprint(String value) {

    private static final Pattern ALLOWED = Pattern.compile("^[0-9a-f]{64}$");

    public ItemFingerprint {
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        value = value.toLowerCase(Locale.ROOT);
        if (!ALLOWED.matcher(value).matches()) {
            throw new IllegalArgumentException("fingerprint must be 64 hexadecimal characters, got: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
