package com.example.drilling.agents;

import com.example.drilling.domain.ScenarioPhase;
import com.example.drilling.domain.TelemetryReading;

import java.time.Instant;

public class TelemetryProducer {

    private final String rigId;
    private double measuredDepth = 10200.0;

    public TelemetryProducer(String rigId) {
        this.rigId = rigId;
    }

    public TelemetryReading generate(ScenarioPhase phase, Instant timestamp) {
        measuredDepth += depthIncrement(phase);

        return switch (phase) {
            case NORMAL_OPS -> reading(timestamp, 185000, 3200, 12500, 120, 25000, 650, 650, 652, 800.0, 10.2, 10.2, 45, 0, 85, 12.5, 78.5, 42.1, 1850, 89.2, 275.0);
            case POST_OPTIMIZATION -> reading(timestamp, 195000, 3300, 13500, 120, 30000, 650, 650, 651, 800.5, 10.2, 10.2, 42, 0, 85, 12.5, 88.0, 43.2, 1860, 89.2, 275.0);
            case FORMATION_TRANSITION -> reading(timestamp, 190000, 3100, 14000, 115, 28000, 650, 650, 651, 801.0, 10.2, 10.2, 48, 0, 120, 15.2, 52.0, 44.0, 1870, 89.3, 275.1);
            case NEW_FORMATION_STABLE -> reading(timestamp, 188000, 3150, 13200, 120, 28000, 650, 650, 651, 801.0, 10.2, 10.2, 40, 0, 118, 14.8, 65.0, 45.1, 1855, 89.3, 275.1);
            case DEVELOPING_HAZARD -> reading(timestamp, 188000, 3100, 13300, 120, 30000, 650, 650, 658, 803.0, 10.2, 10.2, 78, 0, 118, 14.8, 68.0, 45.5, 1850, 89.3, 275.1);
            case KICK_INDICATORS -> reading(timestamp, 188000, 2950, 13500, 118, 30000, 650, 650, 665, 805.2, 10.2, 10.3, 145, 0, 118, 14.8, 70.0, 45.8, 1820, 89.3, 275.1);
            case CONTAINMENT -> reading(timestamp, 180000, 3000, 12000, 0, 0, 650, 650, 652, 804.0, 10.5, 10.5, 80, 0, 118, 14.8, 0.0, 45.8, 1900, 89.3, 275.1);
            case CLEARANCE_RESUME -> reading(timestamp, 185000, 3100, 12500, 100, 27000, 650, 650, 651, 801.0, 10.5, 10.5, 35, 0, 118, 14.8, 60.0, 46.0, 1860, 89.3, 275.1);
        };
    }

    private TelemetryReading reading(Instant ts, double hookload, double spp, double torque, double rpm, double wob,
                                      double pumpRate, double flowIn, double flowOut, double pitVol,
                                      double mwIn, double mwOut, double gas, double h2s,
                                      double gamma, double resist, double rop, double block,
                                      double annular, double incl, double azi) {
        return new TelemetryReading(rigId, ts, measuredDepth, hookload, spp, torque, rpm, wob,
            pumpRate, flowIn, flowOut, pitVol, mwIn, mwOut, gas, h2s,
            gamma, resist, rop, block, annular, incl, azi);
    }

    private double depthIncrement(ScenarioPhase phase) {
        return switch (phase) {
            case NORMAL_OPS -> 0.65;
            case POST_OPTIMIZATION -> 0.73;
            case FORMATION_TRANSITION -> 0.43;
            case NEW_FORMATION_STABLE -> 0.54;
            case DEVELOPING_HAZARD -> 0.57;
            case KICK_INDICATORS -> 0.58;
            case CONTAINMENT -> 0.0;
            case CLEARANCE_RESUME -> 0.50;
        };
    }
}
