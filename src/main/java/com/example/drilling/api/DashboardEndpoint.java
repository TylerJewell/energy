package com.example.drilling.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.client.ComponentClient;
import com.example.drilling.application.ScenarioOrchestrator;
import com.example.drilling.application.SimulationStateEntity;
import com.example.drilling.domain.SimulationSnapshot;

import java.util.Map;

@HttpEndpoint("/api/dashboard")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class DashboardEndpoint {

    private static final String SIMULATION_ENTITY_ID = "global-simulation";
    private final ComponentClient componentClient;

    public DashboardEndpoint(ComponentClient componentClient) {
        this.componentClient = componentClient;
    }

    @Get("/")
    public Map<String, Object> getDashboard() {
        ScenarioOrchestrator orchestrator = ScenarioOrchestrator.getInstance();
        if (orchestrator.getEventCount() > 0 || orchestrator.isRunning()) {
            return orchestrator.getDashboardState();
        }

        // Fall back to entity (cross-replica read)
        SimulationSnapshot snapshot = componentClient.forKeyValueEntity(SIMULATION_ENTITY_ID)
            .method(SimulationStateEntity::getSnapshot)
            .invoke();
        return snapshot.dashboardState() != null && !snapshot.dashboardState().isEmpty()
            ? snapshot.dashboardState()
            : orchestrator.getDashboardState();
    }
}
