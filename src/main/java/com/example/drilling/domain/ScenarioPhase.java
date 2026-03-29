package com.example.drilling.domain;

/**
 * 8-phase scenario timeline. Time ranges are in simulated seconds (total 900s = 15 minutes).
 */
public enum ScenarioPhase {
    NORMAL_OPS(0, 120),
    POST_OPTIMIZATION(120, 240),
    FORMATION_TRANSITION(240, 360),
    NEW_FORMATION_STABLE(360, 480),
    DEVELOPING_HAZARD(480, 600),
    KICK_INDICATORS(600, 630),
    CONTAINMENT(630, 750),
    CLEARANCE_RESUME(750, 900);

    private final int startSeconds;
    private final int endSeconds;

    ScenarioPhase(int startSeconds, int endSeconds) {
        this.startSeconds = startSeconds;
        this.endSeconds = endSeconds;
    }

    public int startSeconds() { return startSeconds; }
    public int endSeconds() { return endSeconds; }

    public static ScenarioPhase fromSimulatedSeconds(double seconds) {
        for (ScenarioPhase phase : values()) {
            if (seconds >= phase.startSeconds && seconds < phase.endSeconds) {
                return phase;
            }
        }
        return CLEARANCE_RESUME;
    }
}
