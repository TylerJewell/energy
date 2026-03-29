package com.example.drilling.domain;

import java.util.ArrayList;
import java.util.List;

public record RigState(
    String rigId,
    TelemetryReading latestReading,
    double measuredDepth,
    String formation,
    RigStatus status,
    int telemetryCount,
    List<TelemetryReading> recentReadings
) {
    private static final int MAX_RECENT = 30;

    public static RigState emptyState(String rigId) {
        return new RigState(rigId, null, 0, "Unknown", RigStatus.IDLE, 0, List.of());
    }

    public RigState withReading(TelemetryReading reading) {
        List<TelemetryReading> updated = new ArrayList<>(recentReadings);
        updated.add(reading);
        if (updated.size() > MAX_RECENT) {
            updated = updated.subList(updated.size() - MAX_RECENT, updated.size());
        }
        return new RigState(
            rigId,
            reading,
            reading.measuredDepth(),
            formation,
            RigStatus.DRILLING,
            telemetryCount + 1,
            List.copyOf(updated)
        );
    }

    public RigState withFormation(String newFormation) {
        return new RigState(rigId, latestReading, measuredDepth, newFormation, status, telemetryCount, recentReadings);
    }

    public RigState withStatus(RigStatus newStatus) {
        return new RigState(rigId, latestReading, measuredDepth, formation, newStatus, telemetryCount, recentReadings);
    }
}
