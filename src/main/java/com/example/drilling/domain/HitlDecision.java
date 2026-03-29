package com.example.drilling.domain;

public record HitlDecision(
    String recommendationId,
    Decision decision,
    String approverIdentity,
    int reviewDurationSeconds,
    String modificationDetails,
    boolean rubberStampFlag
) {}
