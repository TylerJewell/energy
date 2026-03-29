package com.example.drilling.application;

import akka.Done;
import akka.javasdk.annotations.Component;
import akka.javasdk.eventsourcedentity.EventSourcedEntity;
import akka.javasdk.eventsourcedentity.EventSourcedEntityContext;
import com.example.drilling.domain.RigEvent;
import com.example.drilling.domain.RigState;
import com.example.drilling.domain.TelemetryReading;

@Component(id = "rig")
public class RigEntity extends EventSourcedEntity<RigState, RigEvent> {

    private final String entityId;

    public RigEntity(EventSourcedEntityContext context) {
        this.entityId = context.entityId();
    }

    public record IngestTelemetryCommand(TelemetryReading reading) {}

    @Override
    public RigState emptyState() {
        return RigState.emptyState(entityId);
    }

    public Effect<Done> ingestTelemetry(IngestTelemetryCommand command) {
        var event = new RigEvent.TelemetryReceived(command.reading());
        return effects().persist(event).thenReply(state -> Done.getInstance());
    }

    public ReadOnlyEffect<RigState> getState() {
        return effects().reply(currentState());
    }

    @Override
    public RigState applyEvent(RigEvent event) {
        return switch (event) {
            case RigEvent.TelemetryReceived e -> currentState().withReading(e.reading());
            case RigEvent.SensorAnomalyDetected e -> currentState();
        };
    }
}
