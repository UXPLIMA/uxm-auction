package com.uxplima.auction.adapter.outbound.item;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

import com.uxplima.auction.domain.ItemFingerprint;

final class Fingerprints {

    private Fingerprints() {}

    static ItemFingerprint of(String canonical) {
        Objects.requireNonNull(canonical, "canonical");
        return of(canonical.getBytes(StandardCharsets.UTF_8));
    }

    static ItemFingerprint of(byte[] canonical) {
        Objects.requireNonNull(canonical, "canonical");
        return new ItemFingerprint(HexFormat.of().formatHex(digest().digest(canonical)));
    }

    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException never) {
            throw new IllegalStateException("SHA-256 is not available", never);
        }
    }
}
