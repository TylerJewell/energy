package com.example.drilling.application;

import akka.Done;
import akka.javasdk.testkit.EventSourcedTestKit;
import com.example.drilling.domain.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class DrillingOperationEntityTest {

    @Test
    void shouldStartOperation() {
        var testKit = EventSourcedTestKit.of("op-001", DrillingOperationEntity::new);
        var result = testKit.method(DrillingOperationEntity::startOperation)
            .invoke(new DrillingOperationEntity.StartOperationCommand("PB-2847"));

        assertTrue(result.isReply());
        var state = testKit.getState();
        assertEquals("PB-2847", state.rigId());
        assertEquals(OperationStatus.IN_PROGRESS, state.status());
    }

    @Test
    void shouldRecordEventInAnyState() {
        var testKit = EventSourcedTestKit.of("op-001", DrillingOperationEntity::new);

        // Record event before starting (empty state)
        var event = createCoordinationEvent(1);
        var result = testKit.method(DrillingOperationEntity::recordEvent)
            .invoke(new DrillingOperationEntity.RecordEventCommand(event));
        assertTrue(result.isReply());

        // Start operation
        testKit.method(DrillingOperationEntity::startOperation)
            .invoke(new DrillingOperationEntity.StartOperationCommand("PB-2847"));

        // Record event in IN_PROGRESS state
        result = testKit.method(DrillingOperationEntity::recordEvent)
            .invoke(new DrillingOperationEntity.RecordEventCommand(createCoordinationEvent(2)));
        assertTrue(result.isReply());

        // Halt
        testKit.method(DrillingOperationEntity::haltOperation)
            .invoke(new DrillingOperationEntity.HaltCommand("kick", "KICK"));

        // Record event in HALTED state — must NOT be rejected
        result = testKit.method(DrillingOperationEntity::recordEvent)
            .invoke(new DrillingOperationEntity.RecordEventCommand(createCoordinationEvent(3)));
        assertTrue(result.isReply());

        assertEquals(3, testKit.getState().eventCount());
    }

    @Test
    void shouldHaltAndResume() {
        var testKit = EventSourcedTestKit.of("op-001", DrillingOperationEntity::new);
        testKit.method(DrillingOperationEntity::startOperation)
            .invoke(new DrillingOperationEntity.StartOperationCommand("PB-2847"));

        testKit.method(DrillingOperationEntity::haltOperation)
            .invoke(new DrillingOperationEntity.HaltCommand("Well control event", "KICK"));
        assertEquals(OperationStatus.HALTED, testKit.getState().status());

        testKit.method(DrillingOperationEntity::resumeOperation)
            .invoke(new DrillingOperationEntity.ResumeCommand("supervisor-martinez", "Connection gas confirmed"));
        assertEquals(OperationStatus.IN_PROGRESS, testKit.getState().status());
    }

    @Test
    void shouldComplete() {
        var testKit = EventSourcedTestKit.of("op-001", DrillingOperationEntity::new);
        testKit.method(DrillingOperationEntity::startOperation)
            .invoke(new DrillingOperationEntity.StartOperationCommand("PB-2847"));
        testKit.method(DrillingOperationEntity::completeOperation).invoke();
        assertEquals(OperationStatus.COMPLETED, testKit.getState().status());
    }

    private CoordinationEvent createCoordinationEvent(int seq) {
        return new CoordinationEvent(
            "evt-" + seq, CoordinationEventType.TELEMETRY_INGESTION,
            Instant.now(), CoordinationEvent.genesisHash(), "op-001", seq,
            "{\"test\":true}");
    }
}
