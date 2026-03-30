package com.example.drilling.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.http.AbstractHttpEndpoint;
import com.example.drilling.application.ScenarioOrchestrator;
import com.example.drilling.application.SimulationStateEntity;
import com.example.drilling.domain.CoordinationEvent;
import com.example.drilling.domain.SimulationSnapshot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@HttpEndpoint("/api/simulation")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class SimulationEndpoint extends AbstractHttpEndpoint {

    private static final String SIMULATION_ENTITY_ID = "global-simulation";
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

        // Try local orchestrator first
        ScenarioOrchestrator orchestrator = ScenarioOrchestrator.getInstance();
        if (orchestrator.getEventCount() > 0) {
            return streamFromOrchestrator(orchestrator, after, limit);
        }

        // Fall back to entity (cross-replica read)
        SimulationSnapshot snapshot = componentClient.forKeyValueEntity(SIMULATION_ENTITY_ID)
            .method(SimulationStateEntity::getSnapshot)
            .invoke();

        List<CoordinationEvent> allEvents = snapshot.events();
        int totalCount = allEvents.size();
        int end = Math.min(after + limit, totalCount);
        List<CoordinationEvent> page = after < totalCount ? allEvents.subList(after, end) : List.of();
        int nextAfter = after + page.size();
        int remaining = Math.max(0, totalCount - nextAfter);

        List<Map<String, Object>> eventMaps = page.stream().map(this::toEventMap).toList();
        return new StreamResponse(eventMaps, nextAfter, remaining, snapshot.running());
    }

    private StreamResponse streamFromOrchestrator(ScenarioOrchestrator orchestrator, int after, int limit) {
        List<CoordinationEvent> events = orchestrator.getEvents(after, limit);
        int totalCount = orchestrator.getEventCount();
        int nextAfter = after + events.size();
        int remaining = Math.max(0, totalCount - nextAfter);
        List<Map<String, Object>> eventMaps = events.stream().map(this::toEventMap).toList();
        return new StreamResponse(eventMaps, nextAfter, remaining, orchestrator.isRunning());
    }

    private Map<String, Object> toEventMap(CoordinationEvent e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("eventId", e.eventId());
        m.put("eventType", e.eventType().name());
        m.put("timestamp", e.timestamp().toString());
        m.put("sequence", e.sequence());
        m.put("previousEventHash", e.previousEventHash());
        m.put("executionId", e.executionId());
        m.put("payload", e.payload());
        return m;
    }

    public record StatusResponse(boolean running, String operationId, String phase, long elapsedMs, int eventCount, int tickCount) {}

    @Get("/status")
    public StatusResponse status() {
        ScenarioOrchestrator o = ScenarioOrchestrator.getInstance();
        if (o.getEventCount() > 0 || o.isRunning()) {
            return new StatusResponse(
                o.isRunning(), o.getOperationId(),
                o.getCurrentPhase() != null ? o.getCurrentPhase().name() : "IDLE",
                o.getElapsedMs(), o.getEventCount(), o.getTickCount());
        }

        // Fall back to entity
        SimulationSnapshot snapshot = componentClient.forKeyValueEntity(SIMULATION_ENTITY_ID)
            .method(SimulationStateEntity::getSnapshot)
            .invoke();
        return new StatusResponse(snapshot.running(), snapshot.operationId(),
            snapshot.phase(), snapshot.elapsedMs(), snapshot.eventCount(), snapshot.tickCount());
    }
}
