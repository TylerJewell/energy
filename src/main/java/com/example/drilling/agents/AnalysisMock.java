package com.example.drilling.agents;

import com.example.drilling.domain.AnalysisAssessment;
import com.example.drilling.domain.ScenarioPhase;
import com.example.drilling.domain.TelemetryReading;

import java.util.List;

public class AnalysisMock implements AgentMock<TelemetryReading, AnalysisAssessment> {

    @Override
    public AnalysisAssessment process(TelemetryReading input, ScenarioPhase phase) {
        return switch (phase) {
            case NORMAL_OPS -> new AnalysisAssessment(
                78, 92.0, 38.5, 0.72, "Wolfcamp A", List.of(),
                "ROP 15% below offset average PB-2831. MSE indicates inefficient energy transfer — WOB increase likely to improve.");
            case POST_OPTIMIZATION -> new AnalysisAssessment(
                88, 92.0, 31.2, 0.91, "Wolfcamp A", List.of(),
                "ROP improved 12% following WOB adjustment. Now within 4% of offset performance.");
            case FORMATION_TRANSITION -> new AnalysisAssessment(
                52, null, 45.1, null, "TRANSITIONING", List.of("gamma_shift"),
                "Formation transition detected — gamma ray shift from 85 to 120 API. Entering Wolfcamp B bench. Recalibrating baselines.");
            case NEW_FORMATION_STABLE -> new AnalysisAssessment(
                65, 70.0, 33.8, 0.83, "Wolfcamp B", List.of(),
                "Stabilized in Wolfcamp B. ROP 7% below offset. Torque/drag profile normal for this interval.");
            case DEVELOPING_HAZARD -> new AnalysisAssessment(
                68, 70.0, 34.1, 0.84, "Wolfcamp B", List.of("pit_volume_trend"),
                "Performance nominal but pit volume trending up. Deferring to Hazard Detection.");
            case KICK_INDICATORS, CONTAINMENT -> new AnalysisAssessment(
                0, null, 0, null, "Wolfcamp B", List.of("well_control_event"),
                "Well control event in progress. Analysis suspended.");
            case CLEARANCE_RESUME -> new AnalysisAssessment(
                60, 70.0, 36.2, 0.78, "Wolfcamp B", List.of(),
                "Post-incident operations. Conservative parameters in effect. ROP 14% below offset — acceptable given recent gas event.");
        };
    }
}
