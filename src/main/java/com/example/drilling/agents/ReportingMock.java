package com.example.drilling.agents;

import com.example.drilling.domain.*;

import java.util.List;

public class ReportingMock {

    public ShiftReport generateReport(List<CoordinationEvent> events, String period) {
        int watch = 0, warning = 0, critical = 0;
        int proposed = 0, approved = 0, rejected = 0, modified = 0;
        int halts = 0, formations = 0;

        for (CoordinationEvent event : events) {
            switch (event.eventType()) {
                case HAZARD_DETECTION -> {
                    if (event.payload().contains("WATCH")) watch++;
                    else if (event.payload().contains("WARNING")) warning++;
                    else if (event.payload().contains("CRITICAL")) critical++;
                }
                case OPTIMIZATION_RECOMMENDATION -> proposed++;
                case HITL_DECISION -> {
                    if (event.payload().contains("APPROVED")) approved++;
                    else if (event.payload().contains("REJECTED")) rejected++;
                    else if (event.payload().contains("MODIFIED")) modified++;
                }
                case HALT -> halts++;
                case FORMATION_TRANSITION -> formations++;
                default -> {}
            }
        }

        return new ShiftReport(
            "SHIFT_SUMMARY", period, 847, 72.3, 12,
            new ShiftReport.RecommendationCounts(proposed, approved, rejected, modified),
            new ShiftReport.HazardAlertCounts(watch, warning, critical),
            halts, 12, formations,
            "Drilled 847 ft in Wolfcamp A/B transition. ROP averaged 72 ft/hr. " +
            "One well control event — pit gain and gas increase triggered CRITICAL halt at 10,247 ft MD. " +
            "Supervisor cleared after 12 min (connection gas, not influx). Post-incident operations conservative. No scope violations."
        );
    }
}
