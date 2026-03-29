package com.example.drilling.agents;

import com.example.drilling.domain.*;

import java.util.UUID;

public class OptimizationMock implements AgentMock<AnalysisAssessment, OptimizationRecommendation> {

    @Override
    public OptimizationRecommendation process(AnalysisAssessment input, ScenarioPhase phase) {
        return switch (phase) {
            case NORMAL_OPS -> new OptimizationRecommendation(
                UUID.randomUUID().toString(), "WOB", 25000, 30000, 20, 15,
                "MSE analysis indicates inefficient energy transfer at current WOB. Offset well PB-2831 achieved 91 ft/hr ROP at 30k WOB in this interval. Formation fracture gradient provides margin to 35k. Recommending increase to 30k.",
                new SafetyEnvelopeCheck(true, "5k lbs"),
                ApprovalType.DRILLER);
            case FORMATION_TRANSITION, DEVELOPING_HAZARD, KICK_INDICATORS, CONTAINMENT ->
                null; // Paused or suspended
            case NEW_FORMATION_STABLE -> new OptimizationRecommendation(
                UUID.randomUUID().toString(), "RPM", 120, 110, -8.3, 5,
                "Wolfcamp B bench shows improved ROP at lower RPM in offset wells. Reducing to 110 RPM expected to reduce stick-slip risk and improve directional control.",
                new SafetyEnvelopeCheck(true, null),
                ApprovalType.DRILLER_AND_DD);
            case POST_OPTIMIZATION ->
                null; // Already optimized, no further recommendation
            case CLEARANCE_RESUME -> new OptimizationRecommendation(
                UUID.randomUUID().toString(), "WOB", 30000, 27000, -10, -5,
                "Reducing WOB as conservative measure following gas event. Prioritizing wellbore stability over ROP optimization until sustained normal operations confirmed.",
                new SafetyEnvelopeCheck(true, null),
                ApprovalType.DRILLER);
        };
    }
}
