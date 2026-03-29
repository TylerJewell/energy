package com.example.drilling.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import com.example.drilling.application.ScenarioOrchestrator;

import java.util.Map;

@HttpEndpoint("/api/dashboard")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class DashboardEndpoint {

    @Get("/")
    public Map<String, Object> getDashboard() {
        return ScenarioOrchestrator.getInstance().getDashboardState();
    }
}
