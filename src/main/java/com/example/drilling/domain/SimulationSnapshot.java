package com.example.drilling.domain;

import java.util.List;
import java.util.Map;

public record SimulationSnapshot(
    boolean running,
    String operationId,
    String phase,
    String phaseName,
    long elapsedMs,
    int eventCount,
    int tickCount,
    List<CoordinationEvent> events,
    Map<String, Object> dashboardState
) {
    public static SimulationSnapshot empty() {
        return new SimulationSnapshot(false, null, "IDLE", "Idle", 0, 0, 0, List.of(), Map.of());
    }
}
