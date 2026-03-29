package com.example.drilling.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CoordinationEventTest {

    @Test
    void shouldComputeConsistentHash() {
        var event = new CoordinationEvent("evt-1", CoordinationEventType.TELEMETRY_INGESTION,
            Instant.parse("2026-03-28T14:32:15Z"), CoordinationEvent.genesisHash(),
            "op-001", 1, "{\"test\":true}");

        String hash1 = event.computeHash();
        String hash2 = event.computeHash();
        assertEquals(hash1, hash2);
        assertEquals(64, hash1.length()); // SHA-256 = 64 hex chars
    }

    @Test
    void shouldProduceValidHashChain() {
        String previousHash = CoordinationEvent.genesisHash();
        CoordinationEvent[] events = new CoordinationEvent[5];

        for (int i = 0; i < 5; i++) {
            events[i] = new CoordinationEvent("evt-" + i, CoordinationEventType.ANALYSIS_ASSESSMENT,
                Instant.now(), previousHash, "op-001", i, "{\"seq\":" + i + "}");
            previousHash = events[i].computeHash();
        }

        // Verify chain integrity
        assertEquals(CoordinationEvent.genesisHash(), events[0].previousEventHash());
        for (int i = 1; i < 5; i++) {
            assertEquals(events[i - 1].computeHash(), events[i].previousEventHash());
        }
    }

    @Test
    void shouldDetectTampering() {
        var event1 = new CoordinationEvent("evt-1", CoordinationEventType.TELEMETRY_INGESTION,
            Instant.parse("2026-03-28T14:32:15Z"), CoordinationEvent.genesisHash(),
            "op-001", 1, "{\"original\":true}");
        String hash1 = event1.computeHash();

        // Tampered event (different payload)
        var tampered = new CoordinationEvent("evt-1", CoordinationEventType.TELEMETRY_INGESTION,
            Instant.parse("2026-03-28T14:32:15Z"), CoordinationEvent.genesisHash(),
            "op-001", 1, "{\"original\":false}");
        String hashTampered = tampered.computeHash();

        assertNotEquals(hash1, hashTampered);
    }

    @Test
    void genesisHashShouldBe64Zeros() {
        String genesis = CoordinationEvent.genesisHash();
        assertEquals(64, genesis.length());
        assertTrue(genesis.chars().allMatch(c -> c == '0'));
    }
}
