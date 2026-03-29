package com.example.drilling.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

public record CoordinationEvent(
    String eventId,
    CoordinationEventType eventType,
    Instant timestamp,
    String previousEventHash,
    String executionId,
    int sequence,
    String payload
) {
    public String computeHash() {
        String content = eventId + "|" + eventType + "|" + timestamp + "|" + executionId + "|" + sequence + "|" + payload;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    public static String genesisHash() {
        return "0".repeat(64);
    }
}
