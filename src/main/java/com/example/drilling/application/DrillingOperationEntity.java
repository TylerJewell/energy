package com.example.drilling.application;

import akka.Done;
import akka.javasdk.annotations.Component;
import akka.javasdk.eventsourcedentity.EventSourcedEntity;
import akka.javasdk.eventsourcedentity.EventSourcedEntityContext;
import com.example.drilling.domain.CoordinationEvent;
import com.example.drilling.domain.DrillingOperationEvent;
import com.example.drilling.domain.DrillingOperationState;
import com.example.drilling.domain.OperationStatus;

import java.time.Instant;

@Component(id = "drilling-operation")
public class DrillingOperationEntity extends EventSourcedEntity<DrillingOperationState, DrillingOperationEvent> {

    private final String entityId;

    public DrillingOperationEntity(EventSourcedEntityContext context) {
        this.entityId = context.entityId();
    }

    public record StartOperationCommand(String rigId) {}
    public record RecordEventCommand(CoordinationEvent coordinationEvent) {}
    public record HaltCommand(String reason, String hazardType) {}
    public record ResumeCommand(String clearedBy, String justification) {}

    @Override
    public DrillingOperationState emptyState() {
        return DrillingOperationState.emptyState(entityId);
    }

    public Effect<Done> startOperation(StartOperationCommand command) {
        var event = new DrillingOperationEvent.OperationStarted(command.rigId(), Instant.now());
        return effects().persist(event).thenReply(state -> Done.getInstance());
    }

    // NEVER guarded on status — the audit log must accept events in ALL states
    public Effect<Done> recordEvent(RecordEventCommand command) {
        var event = new DrillingOperationEvent.CoordinationEventRecorded(command.coordinationEvent());
        return effects().persist(event).thenReply(state -> Done.getInstance());
    }

    public Effect<Done> haltOperation(HaltCommand command) {
        if (currentState().status() != OperationStatus.IN_PROGRESS) {
            return effects().error("Can only halt an in-progress operation");
        }
        var event = new DrillingOperationEvent.OperationHalted(command.reason(), command.hazardType());
        return effects().persist(event).thenReply(state -> Done.getInstance());
    }

    public Effect<Done> resumeOperation(ResumeCommand command) {
        if (currentState().status() != OperationStatus.HALTED) {
            return effects().error("Can only resume a halted operation");
        }
        var event = new DrillingOperationEvent.OperationResumed(command.clearedBy(), command.justification());
        return effects().persist(event).thenReply(state -> Done.getInstance());
    }

    public Effect<Done> completeOperation() {
        var event = new DrillingOperationEvent.OperationCompleted(Instant.now());
        return effects().persist(event).thenReply(state -> Done.getInstance());
    }

    public ReadOnlyEffect<DrillingOperationState> getState() {
        return effects().reply(currentState());
    }

    @Override
    public DrillingOperationState applyEvent(DrillingOperationEvent event) {
        return switch (event) {
            case DrillingOperationEvent.OperationStarted e ->
                currentState().withRigId(e.rigId()).withStatus(OperationStatus.IN_PROGRESS);
            case DrillingOperationEvent.CoordinationEventRecorded e ->
                currentState().withEvent(e.coordinationEvent());
            case DrillingOperationEvent.OperationHalted e ->
                currentState().withHalt(e.reason());
            case DrillingOperationEvent.OperationResumed e ->
                currentState().withResume();
            case DrillingOperationEvent.OperationCompleted e ->
                currentState().withStatus(OperationStatus.COMPLETED);
        };
    }
}
