# Implementation Plan: Autonomous Drilling Operations Advisor

**Branch**: `1-drilling-advisor` | **Date**: 2026-03-29 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `/specs/1-drilling-advisor/spec.md`

## Summary

Multi-agent drilling operations advisor built on Akka SDK 3.5 (Java). Five deterministic mock agents monitor a simulated Permian Basin rig (PB-2847) with real-time telemetry streaming, hazard detection with 3-level escalation, HITL approval gates, runtime halt/containment, and a hash-chained coordination log. Dark enterprise dashboard streams events to the browser via lightweight polling. The demo runs an 8-phase scenario in ~10 seconds producing ~487 coordination events.

## Technical Context

**Language/Version**: Java 21+ (Akka SDK 3.5)
**Primary Dependencies**: Akka SDK (Event Sourced Entities, HTTP Endpoints, static resource serving), java.security.MessageDigest (SHA-256), java.util.concurrent.ScheduledExecutorService
**Storage**: Akka Event Sourced Entity journal (built-in)
**Testing**: JUnit 5, Akka TestKit (EventSourcedTestKit, TestKitSupport), Awaitility
**Target Platform**: JVM, local Akka runtime (development), Akka Platform (deployment)
**Project Type**: Web service with embedded static dashboard
**Performance Goals**: Complete 8-phase scenario in <15 seconds wall time, ~487 coordination events, dashboard updates within 1 second
**Constraints**: No external LLM calls, deterministic mock agents, single-service deployment, no separate frontend build
**Scale/Scope**: Single rig demo, 1 concurrent scenario, ~500 events per run

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

### I. Akka SDK First — PASS

All state management uses Akka Event Sourced Entities (RigEntity, DrillingOperationEntity). HTTP Endpoints serve the API and static dashboard. No custom state management or third-party alternatives.

**Justified deviation**: Mock agents are plain Java classes (not Akka Agent components) because they use deterministic pre-scripted responses, not LLM calls. Akka Agents require LLM integration which adds unnecessary complexity. The ScenarioOrchestrator uses ScheduledExecutorService (JDK standard) for tick scheduling because the demo requires tight synchronous control over the tick loop — Akka Timed Actions are per-entity and don't support the global orchestration pattern needed here.

### II. Design Principles — PASS

- **Domain independence**: All domain records (TelemetryReading, CoordinationEvent, HazardAlert, etc.) are pure Java records with zero Akka dependencies.
- **API isolation**: Endpoints define their own request/response types; domain internals are not exposed.
- **Single responsibility**: Each entity, endpoint, and mock agent has a focused purpose.
- **Descriptive naming**: RigEntity, DrillingOperationEntity, AnalysisMock, HazardDetectionMock, OptimizationMock — domain-aligned, no generic names.

### III. Test Coverage — PASS

- Unit tests for domain records (validation, state transitions)
- Entity unit tests using EventSourcedTestKit (command handlers, event application)
- Mock agent unit tests (phase-keyed response verification)
- Endpoint integration tests using TestKitSupport + httpClient
- Hash chain verification test
- Full scenario integration test (start-to-finish event sequence)

### IV. Simplicity — PASS

- No abstractions beyond what's needed: mock agents implement a simple functional interface
- No event bus, message broker, or external service — all in-process
- Vanilla JS dashboard (no React build pipeline) — matches the "no separate frontend build" assumption
- CopyOnWriteArrayList for event buffer — simplest thread-safe collection, no custom data structures

## Project Structure

### Documentation (this feature)

```text
specs/1-drilling-advisor/
├── plan.md              # This file
├── research.md          # Phase 0 output — design decisions
├── data-model.md        # Phase 1 output — entity/record definitions
├── quickstart.md        # Phase 1 output — build/run/test guide
├── contracts/           # Phase 1 output — API endpoint contracts
│   └── api-endpoints.md
├── checklists/
│   └── requirements.md  # Spec quality checklist
└── tasks.md             # Phase 2 output (created by /akka:tasks)
```

### Source Code (repository root)

```text
src/main/java/com/example/drilling/
├── domain/
│   ├── TelemetryReading.java          # Sensor snapshot record (22 fields)
│   ├── CoordinationEvent.java         # Audit event record with hash chain fields
│   ├── CoordinationEventType.java     # 12-type enum
│   ├── AnalysisAssessment.java        # Analysis output record
│   ├── HazardAlert.java               # Hazard detection output record
│   ├── HazardType.java                # 6-type enum
│   ├── HazardSeverity.java            # NORMAL/WATCH/WARNING/CRITICAL enum
│   ├── OptimizationRecommendation.java # Parameter change proposal record
│   ├── SafetyEnvelopeCheck.java       # Safety verification record
│   ├── ApprovalType.java              # DRILLER/DRILLER_AND_MUD_ENGINEER/DRILLER_AND_DD enum
│   ├── HitlDecision.java             # HITL decision record
│   ├── ShiftReport.java              # Shift summary record
│   ├── ScenarioPhase.java            # 8-phase enum with time ranges
│   ├── OperationStatus.java          # IN_PROGRESS/HALTED/COMPLETED enum
│   ├── RigStatus.java                # IDLE/DRILLING/SHUT_IN enum
│   ├── RigState.java                 # Rig entity state record
│   ├── RigEvent.java                 # Rig entity sealed event interface
│   ├── DrillingOperationState.java   # Operation entity state record
│   └── DrillingOperationEvent.java   # Operation entity sealed event interface
│
├── application/
│   ├── RigEntity.java                 # Event Sourced Entity — telemetry persistence
│   ├── DrillingOperationEntity.java   # Event Sourced Entity — coordination log
│   └── ScenarioOrchestrator.java      # Static singleton — tick loop, agent orchestration
│
├── agents/
│   ├── AgentMock.java                 # Functional interface: (input, phase) -> output
│   ├── TelemetryProducer.java         # Generates sensor readings per phase
│   ├── AnalysisMock.java              # Deterministic analysis responses per phase
│   ├── HazardDetectionMock.java       # Deterministic hazard detection per phase
│   ├── OptimizationMock.java          # Deterministic recommendations per phase
│   └── ReportingMock.java             # Shift summary aggregation
│
└── api/
    ├── TelemetryEndpoint.java         # POST /api/telemetry/{rigId}
    ├── OperationEndpoint.java         # GET /api/operations/{operationId}[/events]
    ├── DashboardEndpoint.java         # GET /api/dashboard
    ├── HitlEndpoint.java             # POST /api/hitl/{recommendationId}/decide
    ├── SimulationEndpoint.java        # POST /api/simulation/start, GET .../stream, .../status
    └── StaticResourcesEndpoint.java   # GET /, /styles.css, /app.js, /favicon.ico

src/main/resources/
├── static-resources/
│   ├── index.html                     # Dashboard HTML (dark enterprise theme)
│   ├── styles.css                     # Akka Console Design System tokens + layout
│   └── app.js                         # Polling, rendering, event streaming
├── application.conf                   # Port config, logging
├── include-dev-loggers.xml
└── include-loggers.xml

src/test/java/com/example/drilling/
├── domain/
│   ├── TelemetryReadingTest.java
│   └── CoordinationEventTest.java     # Hash chain verification
├── application/
│   ├── RigEntityTest.java             # EventSourcedTestKit
│   ├── DrillingOperationEntityTest.java
│   └── ScenarioOrchestratorTest.java  # Full scenario run
└── api/
    ├── SimulationEndpointIntegrationTest.java
    ├── DashboardEndpointIntegrationTest.java
    └── TelemetryEndpointIntegrationTest.java
```

**Structure Decision**: Single Akka service with the standard domain/application/api package layout, plus an `agents/` package for mock implementations. Static dashboard files are co-located in `src/main/resources/static-resources/`. No monorepo, no frontend project — everything builds and deploys as one Maven artifact.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Mock agents as plain Java classes (not Akka Agent components) | Agents use deterministic pre-scripted responses, not LLM calls | Akka Agent component requires LLM integration overhead (systemMessage, userMessage, thenReply); mock agents are simple `(input, phase) -> output` functions |
| ScheduledExecutorService for tick loop (not Akka Timed Action) | Scenario requires tight synchronous control — all agents process the same tick sequentially before advancing | Timed Actions are per-entity timers; no built-in support for global orchestration across multiple entities in a single synchronous tick |
| Static singleton for ScenarioOrchestrator (not Akka Entity) | Endpoints are per-request; orchestrator must survive across requests and hold the in-memory event buffer | An entity would add persistence overhead for ephemeral simulation state; the buffer is intentionally in-memory and discarded after each run |
