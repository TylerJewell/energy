package com.example.drilling.domain;

public record SafetyEnvelopeCheck(
    boolean withinEnvelope,
    String fractureGradientMargin
) {}
