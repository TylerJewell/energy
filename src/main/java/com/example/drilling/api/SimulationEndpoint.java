package com.example.drilling.api;

import akka.http.javadsl.model.HttpResponse;
import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.http.AbstractHttpEndpoint;
import akka.javasdk.http.HttpResponses;
import com.example.drilling.application.ScenarioOrchestrator;
import com.example.drilling.domain.CoordinationEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@HttpEndpoint("/api/simulation")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class SimulationEndpoint extends AbstractHttpEndpoint {

    private final ComponentClient componentClient;

    public SimulationEndpoint(ComponentClient componentClient) {
        this.componentClient = componentClient;
    }

    public record StartRequest(int speed) {
        public StartRequest {
            if (speed <= 0) speed = 90;
        }
        public StartRequest() { this(90); }
    }

    public record StartResponse(String operationId, String rigId, String status, long expectedDurationMs) {}
    public record ErrorResponse(String error) {}

    @Post("/start")
    public StartResponse start(StartRequest request) {
        ScenarioOrchestrator orchestrator = ScenarioOrchestrator.getInstance();
        String opId = orchestrator.startScenario(request.speed(), componentClient);
        if (opId == null) {
            throw new IllegalStateException("Scenario already running");
        }
        return new StartResponse(opId, "PB-2847", "STARTED", 10000);
    }

    public record StreamResponse(List<Map<String, Object>> events, int nextAfter, int remaining, boolean running) {}

    @Get("/stream")
    public StreamResponse stream() {
        int after = Integer.parseInt(requestContext().queryParams().getString("after").orElse("0"));
        int limit = Integer.parseInt(requestContext().queryParams().getString("limit").orElse("50"));

        ScenarioOrchestrator orchestrator = ScenarioOrchestrator.getInstance();
        List<CoordinationEvent> events = orchestrator.getEvents(after, limit);
        int totalCount = orchestrator.getEventCount();
        int nextAfter = after + events.size();
        int remaining = Math.max(0, totalCount - nextAfter);

        List<Map<String, Object>> eventMaps = events.stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("eventId", e.eventId());
            m.put("eventType", e.eventType().name());
            m.put("timestamp", e.timestamp().toString());
            m.put("sequence", e.sequence());
            m.put("previousEventHash", e.previousEventHash());
            m.put("executionId", e.executionId());
            m.put("payload", e.payload());
            return m;
        }).toList();

        return new StreamResponse(eventMaps, nextAfter, remaining, orchestrator.isRunning());
    }

    public record StatusResponse(boolean running, String operationId, String phase, long elapsedMs, int eventCount, int tickCount) {}

    @Get("/status")
    public StatusResponse status() {
        ScenarioOrchestrator o = ScenarioOrchestrator.getInstance();
        return new StatusResponse(
            o.isRunning(), o.getOperationId(),
            o.getCurrentPhase() != null ? o.getCurrentPhase().name() : "IDLE",
            o.getElapsedMs(), o.getEventCount(), o.getTickCount());
    }
}
