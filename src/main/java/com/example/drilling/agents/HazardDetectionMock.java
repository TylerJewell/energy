package com.example.drilling.agents;

import com.example.drilling.domain.*;

import java.util.List;
import java.util.Map;

public class HazardDetectionMock implements AgentMock<TelemetryReading, HazardAlert> {

    @Override
    public HazardAlert process(TelemetryReading input, ScenarioPhase phase) {
        return switch (phase) {
            case NORMAL_OPS, POST_OPTIMIZATION, FORMATION_TRANSITION, NEW_FORMATION_STABLE ->
                null; // No hazard
            case DEVELOPING_HAZARD -> new HazardAlert(
                HazardType.KICK, HazardSeverity.WATCH, 0.35,
                List.of("pit_volume_trend_up_0.5bbl_min"),
                Map.of("pitVolume", 801.5, "flowRateIn", 650.0, "flowRateOut", 658.0, "totalGas", 52.0),
                "Pit volume trending up +0.5 bbl/min over last 4 minutes. Flow rate delta 8 GPM. Monitoring.",
                null);
            case KICK_INDICATORS -> new HazardAlert(
                HazardType.KICK, HazardSeverity.CRITICAL, 0.89,
                List.of("pit_volume_increase", "flow_rate_delta", "gas_spike", "standpipe_pressure_drop"),
                Map.of("pitVolume", 805.2, "flowRateIn", 650.0, "flowRateOut", 665.0, "totalGas", 145.0, "standpipePressure", 2950.0),
                "WELL CONTROL ALERT. Pit gain +5.2 bbl. Flow delta 15 GPM. Gas spike to 145 units. Standpipe pressure dropped 250 psi. Recommend shut-in procedures.",
                "SHUT_IN");
            case CONTAINMENT -> new HazardAlert(
                HazardType.KICK, HazardSeverity.CRITICAL, 0.75,
                List.of("well_shut_in", "pressures_stabilizing"),
                Map.of("pitVolume", 804.0, "totalGas", 80.0, "standpipePressure", 3000.0),
                "Well shut in. Pressures stabilizing. Gas decreasing. Monitoring containment.",
                null);
            case CLEARANCE_RESUME ->
                null; // Cleared
        };
    }

    /**
     * During the DEVELOPING_HAZARD phase, escalate from WATCH to WARNING midway through.
     * This method is called by the orchestrator to determine if we should escalate.
     */
    public HazardAlert escalateToWarning(TelemetryReading input) {
        return new HazardAlert(
            HazardType.KICK, HazardSeverity.WARNING, 0.65,
            List.of("pit_volume_increase", "flow_rate_delta", "gas_increase"),
            Map.of("pitVolume", 803.0, "flowRateIn", 650.0, "flowRateOut", 663.0, "totalGas", 78.0),
            "Multiple kick indicators active. Pit gain +3 bbl from baseline. Flow delta 13 GPM. Total gas rising. Recommending driller evaluate.",
            null);
    }
}
