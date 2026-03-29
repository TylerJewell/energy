package com.example.drilling.domain;

public record OptimizationRecommendation(
    String recommendationId,
    String parameter,
    double currentValue,
    double recommendedValue,
    double changePct,
    double expectedRopImprovement,
    String rationale,
    SafetyEnvelopeCheck safetyEnvelopeCheck,
    ApprovalType requiredApproval
) {}
