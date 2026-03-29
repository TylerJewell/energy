package com.example.drilling.domain;

import java.util.List;
import java.util.Map;

public record HazardAlert(
    HazardType hazardType,
    HazardSeverity severity,
    double confidence,
    List<String> indicators,
    Map<String, Double> sensorSnapshot,
    String narrative,
    String recommendedResponse
) {}
