package com.example.drilling.application;

import akka.javasdk.client.ComponentClient;
import com.example.drilling.agents.*;
import com.example.drilling.domain.*;
import com.example.drilling.domain.SimulationSnapshot;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

public class ScenarioOrchestrator {

    private static final Logger logger = Logger.getLogger(ScenarioOrchestrator.class.getName());
    private static final String SIMULATION_ENTITY_ID = "global-simulation";

    private static volatile ScenarioOrchestrator instance;

    public static ScenarioOrchestrator getInstance() {
        if (instance == null) {
            synchronized (ScenarioOrchestrator.class) {
                if (instance == null) {
                    instance = new ScenarioOrchestrator();
                }
            }
        }
        return instance;
    }

    // Simulation state
    private volatile boolean running = false;
    private ComponentClient componentClient;
    private String operationId;
    private String rigId = "PB-2847";
    private int speed = 90;
    private long startTimeMs;
    private int tickCount;
    private int eventSequence;
    private String lastHash;
    private ScenarioPhase currentPhase;
    private HazardSeverity currentSeverity = HazardSeverity.NORMAL;
    private boolean halted = false;
    private boolean optimizationPaused = false;
    private boolean formationTransitionHandled = false;
    private boolean firstPostTransitionRecommendation = true;
    private String activeRecommendationId;
    private int simulatedHitlTicksRemaining = 0;
    private OptimizationRecommendation pendingRecommendation;
    private boolean hazardEscalatedToWarning = false;
    private boolean reportGenerated = false;

    // Agents
    private TelemetryProducer telemetryProducer;
    private final AnalysisMock analysisMock = new AnalysisMock();
    private final HazardDetectionMock hazardMock = new HazardDetectionMock();
    private final OptimizationMock optimizationMock = new OptimizationMock();
    private final ReportingMock reportingMock = new ReportingMock();

    // Event buffer
    private final CopyOnWriteArrayList<CoordinationEvent> eventBuffer = new CopyOnWriteArrayList<>();

    // Scheduling
    private ScheduledExecutorService scheduler;

    // Dashboard state
    private volatile TelemetryReading latestReading;
    private volatile AnalysisAssessment latestAssessment;
    private volatile HazardAlert latestHazardAlert;
    private int recommendationsProposed = 0;
    private int recommendationsApproved = 0;
    private int hazardAlertCount = 0;
    private int haltCount = 0;

    // Timing
    private double simulatedSecondsPerTick;
    private double simulatedElapsed = 0;

    public synchronized String startScenario(int speed, ComponentClient componentClient) {
        if (running) {
            return null; // Already running
        }

        this.speed = speed;
        this.running = true;
        this.componentClient = componentClient;
        this.startTimeMs = System.currentTimeMillis();
        this.tickCount = 0;
        this.eventSequence = 0;
        this.lastHash = CoordinationEvent.genesisHash();
        this.currentPhase = ScenarioPhase.NORMAL_OPS;
        this.currentSeverity = HazardSeverity.NORMAL;
        this.halted = false;
        this.optimizationPaused = false;
        this.formationTransitionHandled = false;
        this.firstPostTransitionRecommendation = true;
        this.activeRecommendationId = null;
        this.simulatedHitlTicksRemaining = 0;
        this.pendingRecommendation = null;
        this.hazardEscalatedToWarning = false;
        this.reportGenerated = false;
        this.latestReading = null;
        this.latestAssessment = null;
        this.latestHazardAlert = null;
        this.recommendationsProposed = 0;
        this.recommendationsApproved = 0;
        this.hazardAlertCount = 0;
        this.haltCount = 0;
        this.simulatedElapsed = 0;

        eventBuffer.clear();

        String timestamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(java.time.LocalDateTime.now());
        this.operationId = rigId + "-" + timestamp;
        this.telemetryProducer = new TelemetryProducer(rigId);

        int tickIntervalMs = 100;
        long targetWallMs = (long)(speed * 111.0); // ~10 seconds at speed=90
        int targetTicks = (int)(targetWallMs / tickIntervalMs);
        this.simulatedSecondsPerTick = 900.0 / targetTicks;

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            try {
                processTick();
            } catch (Exception e) {
                System.err.println("Tick error: " + e.getMessage());
                e.printStackTrace();
            }
        }, 0, tickIntervalMs, TimeUnit.MILLISECONDS);

        return operationId;
    }

    private void processTick() {
        if (!running) return;

        // Advance tick counter FIRST (unconditionally)
        tickCount++;
        eventSequence++;
        simulatedElapsed += simulatedSecondsPerTick;

        // Determine phase
        ScenarioPhase previousPhase = currentPhase;
        currentPhase = ScenarioPhase.fromSimulatedSeconds(simulatedElapsed);

        // Check if scenario is complete
        if (simulatedElapsed >= 900) {
            completeScenario();
            return;
        }

        Instant simTimestamp = Instant.now();

        // 1. Telemetry
        TelemetryReading reading = telemetryProducer.generate(currentPhase, simTimestamp);
        latestReading = reading;
        addEvent(CoordinationEventType.TELEMETRY_INGESTION, simTimestamp,
            "{\"rigId\":\"" + rigId + "\",\"depth\":" + reading.measuredDepth() +
            ",\"rop\":" + reading.rop() + ",\"phase\":\"" + currentPhase + "\"}");

        // 2. Analysis
        AnalysisAssessment assessment = analysisMock.process(reading, currentPhase);
        latestAssessment = assessment;
        addEvent(CoordinationEventType.ANALYSIS_ASSESSMENT, simTimestamp,
            "{\"ropActual\":" + assessment.ropActual() +
            ",\"ropPredicted\":" + assessment.ropPredicted() +
            ",\"mse\":" + assessment.mse() +
            ",\"efficiencyScore\":" + assessment.efficiencyScore() +
            ",\"formation\":\"" + assessment.formation() +
            "\",\"gapAnalysis\":\"" + escapeJson(assessment.gapAnalysis()) + "\"}");

        // 3. Formation transition detection
        if (currentPhase == ScenarioPhase.FORMATION_TRANSITION && !formationTransitionHandled) {
            formationTransitionHandled = true;
            optimizationPaused = true;
            firstPostTransitionRecommendation = true;
            addEvent(CoordinationEventType.FORMATION_TRANSITION, simTimestamp,
                "{\"previousFormation\":\"Wolfcamp A\",\"newFormation\":\"Wolfcamp B\"" +
                ",\"measuredDepth\":" + reading.measuredDepth() +
                ",\"detectionMethod\":\"gamma_ray_shift\"}");
        }
        if (currentPhase == ScenarioPhase.NEW_FORMATION_STABLE && optimizationPaused) {
            optimizationPaused = false;
        }

        // 4. Hazard detection
        HazardAlert hazard = hazardMock.process(reading, currentPhase);

        // Mid-phase escalation: WATCH -> WARNING within DEVELOPING_HAZARD
        if (currentPhase == ScenarioPhase.DEVELOPING_HAZARD && !hazardEscalatedToWarning
                && simulatedElapsed > 540) { // Midway through developing hazard
            hazard = hazardMock.escalateToWarning(reading);
            hazardEscalatedToWarning = true;
        }

        if (hazard != null) {
            latestHazardAlert = hazard;
            HazardSeverity newSeverity = hazard.severity();

            if (newSeverity != currentSeverity) {
                currentSeverity = newSeverity;
                hazardAlertCount++;
                addEvent(CoordinationEventType.HAZARD_DETECTION, simTimestamp,
                    "{\"hazardType\":\"" + hazard.hazardType() +
                    "\",\"severity\":\"" + hazard.severity() +
                    "\",\"confidence\":" + hazard.confidence() +
                    ",\"narrative\":\"" + escapeJson(hazard.narrative()) +
                    "\",\"indicators\":" + toJsonArray(hazard.indicators()) +
                    (hazard.recommendedResponse() != null ? ",\"recommendedResponse\":\"" + hazard.recommendedResponse() + "\"" : "") +
                    "}");

                // WARNING: suspend optimization
                if (newSeverity == HazardSeverity.WARNING) {
                    optimizationPaused = true;
                    if (pendingRecommendation != null) {
                        pendingRecommendation = null;
                        simulatedHitlTicksRemaining = 0;
                    }
                }

                // CRITICAL: runtime halt
                if (newSeverity == HazardSeverity.CRITICAL && !halted) {
                    halted = true;
                    haltCount++;
                    optimizationPaused = true;
                    pendingRecommendation = null;
                    simulatedHitlTicksRemaining = 0;
                    activeRecommendationId = null;
                    addEvent(CoordinationEventType.HALT, simTimestamp,
                        "{\"triggerAgent\":\"HazardDetection\",\"hazardType\":\"KICK\"" +
                        ",\"severity\":\"CRITICAL\",\"activeRecommendationsWithdrawn\":[]" +
                        ",\"affectedAgents\":[\"Optimization\"]}");
                }
            }
        }

        // 5. Clearance (during CLEARANCE_RESUME phase)
        if (currentPhase == ScenarioPhase.CLEARANCE_RESUME && halted) {
            halted = false;
            currentSeverity = HazardSeverity.NORMAL;
            latestHazardAlert = null;
            optimizationPaused = false;
            addEvent(CoordinationEventType.HALT_CLEARANCE, simTimestamp,
                "{\"supervisorIdentity\":\"supervisor-martinez\"" +
                ",\"justification\":\"Confirmed connection gas, not influx. Bottoms-up circulated clean. Resuming operations.\"" +
                ",\"haltDurationMinutes\":12}");
        }

        // 6. Optimization (only if not paused/halted)
        if (!optimizationPaused && !halted && pendingRecommendation == null) {
            OptimizationRecommendation rec = optimizationMock.process(assessment, currentPhase);
            if (rec != null) {
                // Check if optimization during WARNING/CRITICAL (scope violation)
                if (currentSeverity == HazardSeverity.WARNING || currentSeverity == HazardSeverity.CRITICAL) {
                    addEvent(CoordinationEventType.SCOPE_VIOLATION, simTimestamp,
                        "{\"violatingAgent\":\"Optimization\",\"attemptedAction\":\"generate_recommendation\"" +
                        ",\"boundaryViolated\":\"Cannot recommend during " + currentSeverity + "\"}");
                } else {
                    pendingRecommendation = rec;
                    activeRecommendationId = rec.recommendationId();
                    recommendationsProposed++;

                    ApprovalType approval = rec.requiredApproval();
                    if (firstPostTransitionRecommendation && currentPhase.ordinal() >= ScenarioPhase.NEW_FORMATION_STABLE.ordinal()) {
                        approval = ApprovalType.DRILLER_AND_DD;
                        firstPostTransitionRecommendation = false;
                    }

                    addEvent(CoordinationEventType.OPTIMIZATION_RECOMMENDATION, simTimestamp,
                        "{\"recommendationId\":\"" + rec.recommendationId() +
                        "\",\"parameter\":\"" + rec.parameter() +
                        "\",\"currentValue\":" + rec.currentValue() +
                        ",\"recommendedValue\":" + rec.recommendedValue() +
                        ",\"changePct\":" + rec.changePct() +
                        ",\"expectedRopImprovement\":" + rec.expectedRopImprovement() +
                        ",\"rationale\":\"" + escapeJson(rec.rationale()) +
                        "\",\"requiredApproval\":\"" + approval + "\"}");

                    addEvent(CoordinationEventType.HITL_GATE, simTimestamp,
                        "{\"recommendationId\":\"" + rec.recommendationId() +
                        "\",\"approverRoleRequired\":\"" + approval +
                        "\",\"parametersProposed\":{\"" + rec.parameter() + "\":" + rec.recommendedValue() + "}}");

                    // Simulate approval delay
                    boolean postIncident = currentPhase == ScenarioPhase.CLEARANCE_RESUME;
                    double approvalSeconds = postIncident ? 90 : 45;
                    simulatedHitlTicksRemaining = Math.max(1, (int)(approvalSeconds / simulatedSecondsPerTick));
                }
            }
        }

        // 7. HITL approval countdown
        if (pendingRecommendation != null && simulatedHitlTicksRemaining > 0) {
            simulatedHitlTicksRemaining--;
            if (simulatedHitlTicksRemaining <= 0) {
                boolean postIncident = currentPhase == ScenarioPhase.CLEARANCE_RESUME;
                int reviewDuration = postIncident ? 90 : 45;
                boolean rubberStamp = reviewDuration < 15;

                addEvent(CoordinationEventType.HITL_DECISION, simTimestamp,
                    "{\"recommendationId\":\"" + pendingRecommendation.recommendationId() +
                    "\",\"decision\":\"APPROVED\"" +
                    ",\"approverIdentity\":\"driller-johnson\"" +
                    ",\"reviewDurationSeconds\":" + reviewDuration +
                    ",\"rubberStampFlag\":" + rubberStamp + "}");

                recommendationsApproved++;

                addEvent(CoordinationEventType.OPTIMIZATION_EXECUTED, simTimestamp,
                    "{\"recommendationId\":\"" + pendingRecommendation.recommendationId() +
                    "\",\"parameter\":\"" + pendingRecommendation.parameter() +
                    "\",\"newValue\":" + pendingRecommendation.recommendedValue() + "}");

                pendingRecommendation = null;
                activeRecommendationId = null;
            }
        }

        // Persist snapshot for cross-replica reads
        persistSnapshot();
    }

    private void completeScenario() {
        if (!reportGenerated) {
            reportGenerated = true;
            ShiftReport report = reportingMock.generateReport(new ArrayList<>(eventBuffer),
                Instant.now().toString() + "/" + Instant.now().toString());
            addEvent(CoordinationEventType.REPORT_GENERATED, Instant.now(),
                "{\"reportType\":\"SHIFT_SUMMARY\",\"footageDrilled\":" + report.footageDrilled() +
                ",\"averageRop\":" + report.averageRop() +
                ",\"halts\":" + report.halts() +
                ",\"narrative\":\"" + escapeJson(report.narrative()) + "\"}");
        }
        running = false;
        persistSnapshot();
        if (scheduler != null) {
            scheduler.shutdown();
        }
    }

    private void addEvent(CoordinationEventType type, Instant timestamp, String payload) {
        CoordinationEvent event = new CoordinationEvent(
            UUID.randomUUID().toString(), type, timestamp,
            lastHash, operationId, eventSequence++, payload);
        lastHash = event.computeHash();
        eventBuffer.add(event);
    }

    private void persistSnapshot() {
        if (componentClient == null) return;
        try {
            SimulationSnapshot snapshot = new SimulationSnapshot(
                running, operationId,
                currentPhase != null ? currentPhase.name() : "IDLE",
                currentPhase != null ? formatPhaseName(currentPhase) : "Idle",
                getElapsedMs(), eventBuffer.size(), tickCount,
                new ArrayList<>(eventBuffer),
                getDashboardState()
            );
            componentClient.forKeyValueEntity(SIMULATION_ENTITY_ID)
                .method(SimulationStateEntity::updateSnapshot)
                .invoke(snapshot);
        } catch (Exception e) {
            logger.warning("Failed to persist snapshot: " + e.getMessage());
        }
    }

    // --- Public API ---

    public List<CoordinationEvent> getEvents(int afterIndex, int limit) {
        int size = eventBuffer.size();
        if (afterIndex >= size) return List.of();
        int end = Math.min(afterIndex + limit, size);
        return new ArrayList<>(eventBuffer.subList(afterIndex, end));
    }

    public int getEventCount() { return eventBuffer.size(); }
    public boolean isRunning() { return running; }
    public String getOperationId() { return operationId; }
    public ScenarioPhase getCurrentPhase() { return currentPhase; }
    public int getTickCount() { return tickCount; }
    public long getElapsedMs() { return running ? System.currentTimeMillis() - startTimeMs : 0; }

    public Map<String, Object> getDashboardState() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("rigId", rigId);
        state.put("phase", currentPhase != null ? currentPhase.name() : "IDLE");
        state.put("phaseName", currentPhase != null ? formatPhaseName(currentPhase) : "Idle");
        state.put("operationStatus", running ? (halted ? "HALTED" : "IN_PROGRESS") : "IDLE");
        state.put("measuredDepth", latestReading != null ? latestReading.measuredDepth() : 0);
        state.put("formation", latestAssessment != null ? latestAssessment.formation() : "Unknown");

        Map<String, Object> sensors = new LinkedHashMap<>();
        if (latestReading != null) {
            sensors.put("rop", sensorData(latestReading.rop(), "ft/hr", sensorStatus(latestReading.rop(), 50, 30)));
            sensors.put("wob", sensorData(latestReading.wob(), "lbs", "normal"));
            sensors.put("pitVolume", sensorData(latestReading.pitVolume(), "bbl", sensorStatus(latestReading.pitVolume(), 802, 805)));
            sensors.put("flowDelta", sensorData(latestReading.flowRateOut() - latestReading.flowRateIn(), "GPM", sensorStatus(latestReading.flowRateOut() - latestReading.flowRateIn(), 10, 15)));
            sensors.put("totalGas", sensorData(latestReading.totalGas(), "units", sensorStatus(latestReading.totalGas(), 60, 100)));
            sensors.put("standpipePressure", sensorData(latestReading.standpipePressure(), "psi", sensorStatus(3200 - latestReading.standpipePressure(), 100, 200)));
        }
        state.put("sensors", sensors);
        state.put("hazardSeverity", currentSeverity != null ? currentSeverity.name() : "NORMAL");
        state.put("hazardType", latestHazardAlert != null ? latestHazardAlert.hazardType().name() : null);

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("coordinationEvents", eventBuffer.size());
        kpis.put("recommendationsApproved", recommendationsApproved);
        kpis.put("recommendationsProposed", recommendationsProposed);
        kpis.put("hazardAlerts", hazardAlertCount);
        kpis.put("runtimeHalts", haltCount);
        state.put("kpis", kpis);

        Map<String, Object> sim = new LinkedHashMap<>();
        sim.put("running", running);
        sim.put("elapsedMs", getElapsedMs());
        sim.put("totalEvents", eventBuffer.size());
        state.put("simulation", sim);

        return state;
    }

    private Map<String, Object> sensorData(double value, String unit, String status) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("value", Math.round(value * 10.0) / 10.0);
        data.put("unit", unit);
        data.put("status", status);
        return data;
    }

    private String sensorStatus(double value, double warnThreshold, double critThreshold) {
        if (value >= critThreshold) return "critical";
        if (value >= warnThreshold) return "warning";
        return "normal";
    }

    private String formatPhaseName(ScenarioPhase phase) {
        return switch (phase) {
            case NORMAL_OPS -> "Normal Operations";
            case POST_OPTIMIZATION -> "Post-Optimization";
            case FORMATION_TRANSITION -> "Formation Transition";
            case NEW_FORMATION_STABLE -> "New Formation Stable";
            case DEVELOPING_HAZARD -> "Developing Hazard";
            case KICK_INDICATORS -> "Kick Indicators";
            case CONTAINMENT -> "Containment";
            case CLEARANCE_RESUME -> "Clearance & Resume";
        };
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    private String toJsonArray(java.util.List<String> items) {
        if (items == null || items.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(escapeJson(items.get(i))).append("\"");
        }
        return sb.append("]").toString();
    }
}
