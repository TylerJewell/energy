package com.example.drilling.domain;

public record DrillingOperationState(
    String operationId,
    String rigId,
    OperationStatus status,
    int eventCount,
    String lastEventHash,
    HazardSeverity hazardSeverity,
    String activeRecommendationId,
    String haltReason
) {
    public static DrillingOperationState emptyState(String operationId) {
        return new DrillingOperationState(
            operationId, "", OperationStatus.IN_PROGRESS, 0,
            CoordinationEvent.genesisHash(), HazardSeverity.NORMAL, null, null
        );
    }

    public DrillingOperationState withEvent(CoordinationEvent event) {
        return new DrillingOperationState(
            operationId, rigId, status, eventCount + 1,
            event.computeHash(), hazardSeverity, activeRecommendationId, haltReason
        );
    }

    public DrillingOperationState withRigId(String rigId) {
        return new DrillingOperationState(operationId, rigId, status, eventCount, lastEventHash, hazardSeverity, activeRecommendationId, haltReason);
    }

    public DrillingOperationState withStatus(OperationStatus newStatus) {
        return new DrillingOperationState(operationId, rigId, newStatus, eventCount, lastEventHash, hazardSeverity, activeRecommendationId, haltReason);
    }

    public DrillingOperationState withHazardSeverity(HazardSeverity severity) {
        return new DrillingOperationState(operationId, rigId, status, eventCount, lastEventHash, severity, activeRecommendationId, haltReason);
    }

    public DrillingOperationState withActiveRecommendation(String recommendationId) {
        return new DrillingOperationState(operationId, rigId, status, eventCount, lastEventHash, hazardSeverity, recommendationId, haltReason);
    }

    public DrillingOperationState withHalt(String reason) {
        return new DrillingOperationState(operationId, rigId, OperationStatus.HALTED, eventCount, lastEventHash, HazardSeverity.CRITICAL, null, reason);
    }

    public DrillingOperationState withResume() {
        return new DrillingOperationState(operationId, rigId, OperationStatus.IN_PROGRESS, eventCount, lastEventHash, HazardSeverity.NORMAL, null, null);
    }
}
