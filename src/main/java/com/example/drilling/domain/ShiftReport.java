package com.example.drilling.domain;

public record ShiftReport(
    String reportType,
    String period,
    double footageDrilled,
    double averageRop,
    int nptMinutes,
    RecommendationCounts recommendations,
    HazardAlertCounts hazardAlerts,
    int halts,
    int haltDurationMinutes,
    int formationTransitions,
    String narrative
) {
    public record RecommendationCounts(int proposed, int approved, int rejected, int modified) {}
    public record HazardAlertCounts(int watch, int warning, int critical) {}
}
