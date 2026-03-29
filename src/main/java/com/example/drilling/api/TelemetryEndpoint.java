package com.example.drilling.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.client.ComponentClient;
import com.example.drilling.application.RigEntity;
import com.example.drilling.domain.TelemetryReading;

import java.util.Map;

@HttpEndpoint("/api/telemetry")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class TelemetryEndpoint {

    private final ComponentClient componentClient;

    public TelemetryEndpoint(ComponentClient componentClient) {
        this.componentClient = componentClient;
    }

    @Post("/{rigId}")
    public Map<String, Object> ingest(String rigId, TelemetryReading reading) {
        componentClient.forEventSourcedEntity(rigId)
            .method(RigEntity::ingestTelemetry)
            .invoke(new RigEntity.IngestTelemetryCommand(reading));
        return Map.of("status", "accepted");
    }
}
