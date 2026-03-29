package com.example.drilling.application;

import akka.Done;
import akka.javasdk.testkit.EventSourcedTestKit;
import com.example.drilling.domain.RigEvent;
import com.example.drilling.domain.RigState;
import com.example.drilling.domain.RigStatus;
import com.example.drilling.domain.TelemetryReading;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class RigEntityTest {

    @Test
    void shouldIngestTelemetryAndUpdateState() {
        var testKit = EventSourcedTestKit.of("PB-2847", RigEntity::new);
        var reading = createReading("PB-2847", 10200.0, 78.5);

        var result = testKit.method(RigEntity::ingestTelemetry)
            .invoke(new RigEntity.IngestTelemetryCommand(reading));

        assertTrue(result.isReply());
        assertEquals(Done.getInstance(), result.getReply());

        var state = testKit.getState();
        assertEquals("PB-2847", state.rigId());
        assertEquals(1, state.telemetryCount());
        assertEquals(10200.0, state.measuredDepth());
        assertEquals(RigStatus.DRILLING, state.status());
        assertNotNull(state.latestReading());
        assertEquals(78.5, state.latestReading().rop());
    }

    @Test
    void shouldTrackMultipleReadings() {
        var testKit = EventSourcedTestKit.of("PB-2847", RigEntity::new);

        for (int i = 0; i < 5; i++) {
            testKit.method(RigEntity::ingestTelemetry)
                .invoke(new RigEntity.IngestTelemetryCommand(createReading("PB-2847", 10200 + i, 78 + i)));
        }

        var state = testKit.getState();
        assertEquals(5, state.telemetryCount());
        assertEquals(5, state.recentReadings().size());
        assertEquals(10204.0, state.measuredDepth());
    }

    @Test
    void shouldReturnState() {
        var testKit = EventSourcedTestKit.of("PB-2847", RigEntity::new);
        var result = testKit.method(RigEntity::getState).invoke();
        assertTrue(result.isReply());
        assertEquals("PB-2847", result.getReply().rigId());
    }

    private TelemetryReading createReading(String rigId, double depth, double rop) {
        return new TelemetryReading(rigId, Instant.now(), depth,
            185000, 3200, 12500, 120, 25000, 650, 650, 652,
            800, 10.2, 10.2, 45, 0, 85, 12.5, rop, 42.1, 1850, 89.2, 275.0);
    }
}
