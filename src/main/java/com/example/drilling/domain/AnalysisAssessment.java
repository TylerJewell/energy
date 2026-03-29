package com.example.drilling.domain;

import java.util.List;

public record AnalysisAssessment(
    double ropActual,
    Double ropPredicted,
    double mse,
    Double efficiencyScore,
    String formation,
    List<String> dysfunctionFlags,
    String gapAnalysis
) {}
