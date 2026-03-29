package com.example.drilling.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.client.ComponentClient;
import com.example.drilling.application.DrillingOperationEntity;
import com.example.drilling.application.ScenarioOrchestrator;
import com.example.drilling.domain.CoordinationEvent;
import com.example.drilling.domain.DrillingOperationState;

import java.util.List;
import java.util.Map;

@HttpEndpoint("/api/operations")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class OperationEndpoint {

    private final ComponentClient componentClient;

    public OperationEndpoint(ComponentClient componentClient) {
        this.componentClient = componentClient;
    }

    @Get("/{operationId}")
    public Map<String, Object> getOperation(String operationId) {
        ScenarioOrchestrator o = ScenarioOrchestrator.getInstance();
        return Map.of(
            "operationId", operationId,
            "rigId", "PB-2847",
            "eventCount", o.getEventCount(),
            "running", o.isRunning()
        );
    }

    public record EventsResponse(String operationId, List<CoordinationEvent> events, int totalCount) {}

    @Get("/{operationId}/events")
    public EventsResponse getEvents(String operationId) {
        ScenarioOrchestrator o = ScenarioOrchestrator.getInstance();
        List<CoordinationEvent> events = o.getEvents(0, Integer.MAX_VALUE);
        return new EventsResponse(operationId, events, events.size());
    }
}
