package com.example.drilling.domain;

import java.time.Instant;

public record TelemetryReading(
    String rigId,
    Instant timestamp,
    double measuredDepth,
    double hookload,
    double standpipePressure,
    double rotaryTorque,
    double rotaryRpm,
    double wob,
    double pumpRate,
    double flowRateIn,
    double flowRateOut,
    double pitVolume,
    double mudWeightIn,
    double mudWeightOut,
    double totalGas,
    double h2s,
    double gammaRay,
    double resistivity,
    double rop,
    double blockPosition,
    double annularPressure,
    double inclination,
    double azimuth
) {}
