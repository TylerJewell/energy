package com.example.drilling.domain;

import akka.javasdk.annotations.TypeName;

public sealed interface RigEvent {

    @TypeName("telemetry-received")
    record TelemetryReceived(TelemetryReading reading) implements RigEvent {}

    @TypeName("sensor-anomaly")
    record SensorAnomalyDetected(String sensorName, String anomalyType, double value) implements RigEvent {}
}
