package com.example.drilling.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;

import java.util.Map;

@HttpEndpoint("/api/hitl")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class HitlEndpoint {

    public record HitlDecisionRequest(String decision, String approverIdentity, int reviewDurationSeconds, String modificationDetails) {}

    @Post("/{recommendationId}/decide")
    public Map<String, Object> decide(String recommendationId, HitlDecisionRequest request) {
        boolean rubberStamp = request.reviewDurationSeconds() < 15;
        return Map.of("status", "recorded", "rubberStampFlag", rubberStamp);
    }
}
