package com.example.drilling.domain;

import akka.javasdk.annotations.TypeName;
import java.time.Instant;

public sealed interface DrillingOperationEvent {

    @TypeName("coordination-event-recorded")
    record CoordinationEventRecorded(CoordinationEvent coordinationEvent) implements DrillingOperationEvent {}

    @TypeName("operation-started")
    record OperationStarted(String rigId, Instant startTime) implements DrillingOperationEvent {}

    @TypeName("operation-halted")
    record OperationHalted(String reason, String hazardType) implements DrillingOperationEvent {}

    @TypeName("operation-resumed")
    record OperationResumed(String clearedBy, String justification) implements DrillingOperationEvent {}

    @TypeName("operation-completed")
    record OperationCompleted(Instant endTime) implements DrillingOperationEvent {}
}
