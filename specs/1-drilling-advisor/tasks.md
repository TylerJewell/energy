# Tasks: Autonomous Drilling Operations Advisor

**Input**: Design documents from `/specs/1-drilling-advisor/`
**Prerequisites**: plan.md, spec.md, data-model.md, contracts/api-endpoints.md, research.md

**Tests**: Test tasks are included as the spec and plan explicitly define test coverage requirements.

**Organization**: Tasks are grouped by user story. US1-US3 (P1) build the core demo. US4-US6 (P2) add audit trail, formation transitions, and dashboard. US7-US8 (P3) add reporting and scope enforcement.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization, package structure, application config

- [x] T001 Create package directories: `src/main/java/com/example/drilling/domain/`, `src/main/java/com/example/drilling/application/`, `src/main/java/com/example/drilling/agents/`, `src/main/java/com/example/drilling/api/`
- [x] T002 Create test package directories: `src/test/java/com/example/drilling/domain/`, `src/test/java/com/example/drilling/application/`, `src/test/java/com/example/drilling/api/`
- [x] T003 Create static resources directory: `src/main/resources/static-resources/`
- [x] T004 Update `pom.xml` to set groupId to `com.example`, artifactId to `drilling-advisor`, and add any needed test dependencies (Awaitility)
- [x] T005 Update `src/main/resources/application.conf` to set service port to 9000

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Domain records, enums, and entity sealed interfaces that ALL user stories depend on

**CRITICAL**: No user story work can begin until this phase is complete

### Enums (all parallelizable — separate files, no dependencies)

- [x] T006 [P] Create `CoordinationEventType` enum (12 types) in `src/main/java/com/example/drilling/domain/CoordinationEventType.java`
- [x] T007 [P] Create `HazardSeverity` enum (NORMAL, WATCH, WARNING, CRITICAL) in `src/main/java/com/example/drilling/domain/HazardSeverity.java`
- [x] T008 [P] Create `HazardType` enum (6 types) in `src/main/java/com/example/drilling/domain/HazardType.java`
- [x] T009 [P] Create `OperationStatus` enum (IN_PROGRESS, HALTED, COMPLETED) in `src/main/java/com/example/drilling/domain/OperationStatus.java`
- [x] T010 [P] Create `RigStatus` enum (IDLE, DRILLING, SHUT_IN) in `src/main/java/com/example/drilling/domain/RigStatus.java`
- [x] T011 [P] Create `ScenarioPhase` enum (8 phases with simulated time ranges) in `src/main/java/com/example/drilling/domain/ScenarioPhase.java`
- [x] T012 [P] Create `Decision` enum (APPROVED, REJECTED, MODIFIED) in `src/main/java/com/example/drilling/domain/Decision.java`
- [x] T013 [P] Create `ApprovalType` enum (DRILLER, DRILLER_AND_MUD_ENGINEER, DRILLER_AND_DD) in `src/main/java/com/example/drilling/domain/ApprovalType.java`

### Domain Records (parallelizable — separate files)

- [x] T014 [P] Create `TelemetryReading` record (22 sensor fields) in `src/main/java/com/example/drilling/domain/TelemetryReading.java`
- [x] T015 [P] Create `CoordinationEvent` record (eventId, eventType, timestamp, previousEventHash, executionId, sequence, payload) in `src/main/java/com/example/drilling/domain/CoordinationEvent.java`
- [x] T016 [P] Create `AnalysisAssessment` record in `src/main/java/com/example/drilling/domain/AnalysisAssessment.java`
- [x] T017 [P] Create `HazardAlert` record (hazardType, severity, confidence, indicators, sensorSnapshot, narrative, recommendedResponse) in `src/main/java/com/example/drilling/domain/HazardAlert.java`
- [x] T018 [P] Create `OptimizationRecommendation` record in `src/main/java/com/example/drilling/domain/OptimizationRecommendation.java`
- [x] T019 [P] Create `SafetyEnvelopeCheck` record in `src/main/java/com/example/drilling/domain/SafetyEnvelopeCheck.java`
- [x] T020 [P] Create `HitlDecision` record in `src/main/java/com/example/drilling/domain/HitlDecision.java`
- [x] T021 [P] Create `ShiftReport` record (with nested RecommendationCounts and HazardAlertCounts records) in `src/main/java/com/example/drilling/domain/ShiftReport.java`

### Entity State and Event Types (depend on enums + records above)

- [x] T022 [P] Create `RigState` record in `src/main/java/com/example/drilling/domain/RigState.java` — fields: rigId, latestReading, measuredDepth, formation, status, telemetryCount, recentReadings. Include `emptyState(rigId)` factory and `withReading(TelemetryReading)` update method.
- [x] T023 [P] Create `RigEvent` sealed interface with `TelemetryReceived` and `SensorAnomalyDetected` records (both with `@TypeName`) in `src/main/java/com/example/drilling/domain/RigEvent.java`
- [x] T024 [P] Create `DrillingOperationState` record in `src/main/java/com/example/drilling/domain/DrillingOperationState.java` — fields: operationId, rigId, status, eventCount, lastEventHash, hazardSeverity, activeRecommendationId, haltReason. Include `emptyState(operationId)` factory and `with*` update methods.
- [x] T025 [P] Create `DrillingOperationEvent` sealed interface with `CoordinationEventRecorded`, `OperationStarted`, `OperationHalted`, `OperationResumed`, `OperationCompleted` records (all with `@TypeName`) in `src/main/java/com/example/drilling/domain/DrillingOperationEvent.java`

### Mock Agent Interface

- [x] T026 Create `AgentMock<I, O>` functional interface with `O process(I input, ScenarioPhase currentPhase)` in `src/main/java/com/example/drilling/agents/AgentMock.java`

### Compile Check

- [x] T027 Run `mvn compile` to verify all foundational types compile cleanly

**Checkpoint**: All domain types, enums, entity state/events, and mock interface ready. User story implementation can now begin.

---

## Phase 3: User Story 1 — Live Drilling Simulation Demo (Priority: P1) MVP

**Goal**: Start a scenario, run the 8-phase tick loop with mock agents, persist telemetry and coordination events, stream events via API.

**Independent Test**: POST /api/simulation/start → scenario runs to completion → GET /api/simulation/stream returns ~487 events across all 8 phases.

### Entities

- [x] T028 [US1] Create `RigEntity` Event Sourced Entity in `src/main/java/com/example/drilling/application/RigEntity.java` — @Component(id="rig"), command handlers: `ingestTelemetry(IngestTelemetryCommand)` persists TelemetryReceived, `getState()` returns RigState. Define IngestTelemetryCommand as inner record. Apply events to state in event handlers.
- [x] T029 [US1] Create `RigEntityTest` unit test using EventSourcedTestKit in `src/test/java/com/example/drilling/application/RigEntityTest.java` — test ingest command persists event, test getState returns updated state, test multiple ingestions update telemetryCount and recentReadings.
- [x] T030 [US1] Create `DrillingOperationEntity` Event Sourced Entity in `src/main/java/com/example/drilling/application/DrillingOperationEntity.java` — @Component(id="drilling-operation"), command handlers: `startOperation(StartOperationCommand)`, `recordEvent(RecordEventCommand)` (NEVER guarded on status), `haltOperation(HaltCommand)`, `resumeOperation(ResumeCommand)`, `completeOperation()`, `getState()`. All command records as inner records.
- [x] T031 [US1] Create `DrillingOperationEntityTest` unit test in `src/test/java/com/example/drilling/application/DrillingOperationEntityTest.java` — test start, recordEvent in all states (IN_PROGRESS, HALTED, COMPLETED), halt, resume, complete. Verify recordEvent is NEVER rejected based on status.

### Mock Agents

- [x] T032 [P] [US1] Create `TelemetryProducer` in `src/main/java/com/example/drilling/agents/TelemetryProducer.java` — generates TelemetryReading per ScenarioPhase with sensor values from the spec's mock data tables (Phase 1: normal ops ROP 78, pit volume 800; Phase 5: pit volume creeping up; Phase 6: gas spike to 145, etc.)
- [x] T033 [P] [US1] Create `AnalysisMock` implementing AgentMock<TelemetryReading, AnalysisAssessment> in `src/main/java/com/example/drilling/agents/AnalysisMock.java` — returns phase-specific assessments from spec section 10.3 mock response table
- [x] T034 [P] [US1] Create `HazardDetectionMock` implementing AgentMock<TelemetryReading, HazardAlert> in `src/main/java/com/example/drilling/agents/HazardDetectionMock.java` — returns null for safe phases, WATCH/WARNING/CRITICAL alerts per spec section 10.4. Nullable return (no alert when safe).
- [x] T035 [P] [US1] Create `OptimizationMock` implementing AgentMock<AnalysisAssessment, OptimizationRecommendation> in `src/main/java/com/example/drilling/agents/OptimizationMock.java` — returns recommendations per spec section 10.5, null when paused/suspended
- [x] T036 [P] [US1] Create `ReportingMock` in `src/main/java/com/example/drilling/agents/ReportingMock.java` — generates ShiftReport by counting event types from a list of CoordinationEvents, produces narrative per spec section 10.6

### Scenario Orchestrator

- [x] T037 [US1] Create `ScenarioOrchestrator` static singleton in `src/main/java/com/example/drilling/application/ScenarioOrchestrator.java` — manages the tick loop via ScheduledExecutorService. Key responsibilities:
  - `startScenario(speed, componentClient)` — initializes state, starts rig entity, starts drilling operation entity, begins tick scheduling
  - `processTick()` — increment eventSequence FIRST, determine ScenarioPhase from elapsed simulated time, call TelemetryProducer, feed to AnalysisMock and HazardDetectionMock, feed analysis to OptimizationMock, simulate HITL timing, manage halt/clearance state machine, create CoordinationEvents with SHA-256 hash chain, buffer events in CopyOnWriteArrayList, persist to entities via ComponentClient
  - `getEvents(afterIndex, limit)` — returns buffered events for streaming
  - `getDashboardState()` — returns current KPIs, sensors, phase, severity
  - `isRunning()`, `getStatus()` — simulation lifecycle
  - Thread-safe with `static volatile` singleton + double-checked locking
  - Speed scaling: `simulatedSecondsPerTick = 900 / targetTicks`

### API Endpoints

- [x] T038 [P] [US1] Create `SimulationEndpoint` in `src/main/java/com/example/drilling/api/SimulationEndpoint.java` — @HttpEndpoint("/api/simulation"), @Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET)):
  - `POST /start` — calls ScenarioOrchestrator.startScenario(), returns operationId + status. 409 if already running.
  - `GET /stream` — query params `after` (int) and `limit` (int, default 50), returns events from orchestrator buffer
  - `GET /status` — returns running, phase, eventCount, elapsedMs
- [x] T039 [P] [US1] Create `TelemetryEndpoint` in `src/main/java/com/example/drilling/api/TelemetryEndpoint.java` — @HttpEndpoint("/api/telemetry"), POST /{rigId} ingests a TelemetryReading via ComponentClient to RigEntity
- [x] T040 [P] [US1] Create `OperationEndpoint` in `src/main/java/com/example/drilling/api/OperationEndpoint.java` — @HttpEndpoint("/api/operations"), GET /{operationId} returns status, GET /{operationId}/events returns full coordination log

### Compile and Test

- [x] T041 [US1] Run `mvn compile` to verify all US1 code compiles
- [x] T042 [US1] Create `ScenarioOrchestratorTest` in `src/test/java/com/example/drilling/application/ScenarioOrchestratorTest.java` — test that a full scenario run produces ~400-500 events, all 8 phases represented, hash chain intact, HALT event present, CLEARANCE event present
- [x] T043 [US1] Create `SimulationEndpointIntegrationTest` in `src/test/java/com/example/drilling/api/SimulationEndpointIntegrationTest.java` — extends TestKitSupport, uses httpClient to POST /api/simulation/start, poll /api/simulation/stream until complete, verify event count and types

**Checkpoint**: Core simulation runs end-to-end. Can start scenario via API and stream all events. This is the MVP.

---

## Phase 4: User Story 2 — Hazard Monitoring and Escalation (Priority: P1)

**Goal**: Verify hazard detection escalates WATCH → WARNING → CRITICAL correctly and triggers runtime halt with recommendation withdrawal.

**Independent Test**: Run scenario, verify hazard severity transitions at correct phases, CRITICAL triggers HALT with all recommendations withdrawn.

**Note**: Most hazard detection logic is already in HazardDetectionMock (T034) and ScenarioOrchestrator (T037). This phase ensures the escalation and halt behavior is correct and tested.

- [x] T044 [US2] Verify and refine hazard escalation logic in `ScenarioOrchestrator.processTick()` — ensure WATCH at developing hazard phase, WARNING when multiple indicators, CRITICAL at kick indicators. Verify optimization is suspended at WARNING, all recommendations withdrawn at CRITICAL.
- [x] T045 [US2] Add halt/containment state machine to `ScenarioOrchestrator` — when CRITICAL: log HALT event, withdraw active recommendations (log withdrawal as coordination event), block OptimizationMock from producing output. On clearance: log HALT_CLEARANCE with supervisor identity + justification, resume optimization with conservative parameters.
- [x] T046 [US2] Create hazard escalation unit test in `src/test/java/com/example/drilling/agents/HazardDetectionMockTest.java` — verify correct severity returned for each ScenarioPhase, verify null for safe phases, verify CRITICAL includes recommendedResponse
- [x] T047 [US2] Add escalation assertions to `ScenarioOrchestratorTest` — verify HAZARD_DETECTION events with severity WATCH, WARNING, CRITICAL appear in correct sequence; verify HALT event immediately follows CRITICAL; verify zero OPTIMIZATION_RECOMMENDATION events between CRITICAL and HALT_CLEARANCE

**Checkpoint**: Hazard escalation pathway fully validated. WATCH → WARNING → CRITICAL → HALT → CLEARANCE sequence proven.

---

## Phase 5: User Story 3 — HITL Approval Gates (Priority: P1)

**Goal**: Optimization recommendations go through HITL gates with appropriate approval roles and timing. Rubber-stamp detection flags fast approvals.

**Independent Test**: Run scenario, verify HITL_GATE and HITL_DECISION events appear with correct approval roles, review durations, and rubber-stamp flags.

- [x] T048 [US3] Add HITL simulation logic to `ScenarioOrchestrator.processTick()` — when OptimizationMock produces a recommendation: log OPTIMIZATION_RECOMMENDATION event, log HITL_GATE event with required approval role, simulate approval delay (45s simulated for routine, 90s post-incident), log HITL_DECISION event with approver identity and review duration, log OPTIMIZATION_EXECUTED event. Track pending recommendation state.
- [x] T049 [US3] Add rubber-stamp detection — when HITL_DECISION review duration < threshold (15s simple, 60s mud weight, 45s formation transition), set rubberStampFlag=true on the HitlDecision record and include flag in coordination event payload
- [x] T050 [US3] Create `OptimizationMockTest` in `src/test/java/com/example/drilling/agents/OptimizationMockTest.java` — verify correct recommendations per phase, verify null during WARNING/CRITICAL, verify required approval types match spec (DRILLER for WOB, DRILLER_AND_DD for first post-transition)
- [x] T051 [US3] Add HITL assertions to `ScenarioOrchestratorTest` — verify HITL_GATE events include correct requiredApproval, verify HITL_DECISION events have realistic review durations, verify no OPTIMIZATION_EXECUTED without preceding HITL_DECISION with APPROVED

**Checkpoint**: HITL governance pipeline fully validated. Every recommendation traces through gate → decision → execution.

---

## Phase 6: User Story 4 — Coordination Log with Hash Chain (Priority: P2)

**Goal**: Every event in the coordination log has SHA-256 hash chain integrity. The chain is verifiable end-to-end.

**Independent Test**: Retrieve full event log after scenario, recompute hashes, verify chain integrity with zero breaks.

- [x] T052 [US4] Create SHA-256 hash utility method in `ScenarioOrchestrator` or a static helper — takes CoordinationEvent fields (eventId, eventType, timestamp, executionId, sequence, payload), computes SHA-256 hex string. Use java.security.MessageDigest.
- [x] T053 [US4] Ensure every CoordinationEvent created in `ScenarioOrchestrator.processTick()` includes previousEventHash from the last event's computed hash. First event uses all-zeros hash.
- [x] T054 [US4] Create `CoordinationEventTest` hash chain verification test in `src/test/java/com/example/drilling/domain/CoordinationEventTest.java` — create a sequence of events, compute hashes, verify chain links are correct, verify tampering with any event breaks the chain
- [x] T055 [US4] Add hash chain integrity assertion to `ScenarioOrchestratorTest` — after full scenario run, iterate all events and verify each event's previousEventHash matches the recomputed hash of the prior event

**Checkpoint**: Tamper-evident audit trail verified. Hash chain passes end-to-end validation.

---

## Phase 7: User Story 5 — Formation Transition Detection (Priority: P2)

**Goal**: Formation transition triggers coordinated multi-agent response: optimization pauses, hazard adjusts, first post-transition recommendation requires enhanced approval.

**Independent Test**: Run scenario through formation transition phase, verify FORMATION_TRANSITION event, optimization pause, and driller + DD approval on first post-transition recommendation.

- [x] T056 [US5] Add formation transition handling to `ScenarioOrchestrator.processTick()` — when AnalysisMock returns formation="TRANSITIONING": log FORMATION_TRANSITION event with previous/new formation, set optimization paused flag, track that next recommendation requires DRILLER_AND_DD approval
- [x] T057 [US5] Verify AnalysisMock returns TRANSITIONING formation during FORMATION_TRANSITION phase and Wolfcamp B after stabilization — add assertions to `AnalysisMockTest` in `src/test/java/com/example/drilling/agents/AnalysisMockTest.java`
- [x] T058 [US5] Add formation transition assertions to `ScenarioOrchestratorTest` — verify FORMATION_TRANSITION event logged between phases 2-3, verify no OPTIMIZATION_RECOMMENDATION events during transition, verify first post-transition recommendation has requiredApproval=DRILLER_AND_DD

**Checkpoint**: Formation transition coordination verified. Multi-agent response pattern proven.

---

## Phase 8: User Story 6 — Enterprise Dashboard (Priority: P2)

**Goal**: Dark-themed dashboard with live sensor gauges, KPI cards, hazard severity panel, streaming coordination log, and halt banner. Real-time updates via polling.

**Independent Test**: Open browser to localhost:9000, start scenario, observe sensor gauges animate, KPIs increment, hazard panel escalate, halt banner pulse, and coordination log stream.

### API Endpoints

- [x] T059 [P] [US6] Create `DashboardEndpoint` in `src/main/java/com/example/drilling/api/DashboardEndpoint.java` — @HttpEndpoint("/api/dashboard"), @Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET)), GET / returns aggregated dashboard state from ScenarioOrchestrator.getDashboardState(): sensors with values/units/status, hazardSeverity, KPI counts, simulation state, rig info
- [x] T060 [P] [US6] Create `HitlEndpoint` in `src/main/java/com/example/drilling/api/HitlEndpoint.java` — @HttpEndpoint("/api/hitl"), POST /{recommendationId}/decide accepts HitlDecision, routes to ScenarioOrchestrator (for demo, this is called by the simulated driller internally, but the endpoint exists for API completeness)
- [x] T061 [P] [US6] Create `StaticResourcesEndpoint` in `src/main/java/com/example/drilling/api/StaticResourcesEndpoint.java` — @HttpEndpoint("/"), explicit @Get routes for /, /styles.css, /app.js, /favicon.ico using HttpResponses.staticResource()

### Dashboard UI

- [x] T062 [US6] Create `src/main/resources/static-resources/styles.css` — Akka Console Design System dark theme:
  - CSS custom properties for all design tokens (colors: background #000, foreground #fff, primary #ffce4a, secondary #00d8dd, success #72d35b, warning #ff9925, danger #fa3823, content1-4 gray scale)
  - Font imports (Instrument Sans Variable, Roboto Mono Variable)
  - CSS Grid layout: sidebar (260px) + main content area
  - Topbar 52px height
  - Card component styles (bg-content1, shadow, rounded-medium 6px)
  - Table styles (border-separate, border-spacing, header bg-content2, row hover bg-content3)
  - Sensor gauge progress bars with color transitions (normal=success, warning=warning, critical=danger)
  - Hazard severity indicators with glowing dot animations
  - Halt banner with pulsing red border animation (2s ease-in-out)
  - KPI metric cards with colored left accent borders
  - Navigation item styles with active highlight (bg-primary/50)
  - Chip/badge styles for event type labels
  - Fade-in animation for new coordination log entries
  - Font weight pattern: font-weight 550 for emphasis
  - Scrollable main content area

- [x] T063 [US6] Create `src/main/resources/static-resources/index.html` — Dashboard structure:
  - Sidebar: AKKA logo/brand, "Drilling Advisor" title, "Permian Basin Demo" subtitle, navigation links (Dashboard, Coordination Log, Hazard & Halt Events, HITL Decisions), "Start Scenario" button, rig status section (ID, phase badge, depth, formation, telemetry count)
  - Main content: halt banner (hidden by default), 4 KPI metric cards row (Coordination Events, Recommendations Approved/Proposed, Hazard Alerts, Runtime Halts), 2-column row with sensor gauges (6 gauges: ROP, WOB, Pit Volume, Flow Delta, Total Gas, Standpipe Pressure) and hazard detection panel (4 severity levels with clickable dots), coordination log table (sticky header, scrollable body, color-coded event type column)

- [x] T064 [US6] Create `src/main/resources/static-resources/app.js` — Dashboard logic:
  - `startScenario()` — POST /api/simulation/start, begin polling
  - `pollStream()` — GET /api/simulation/stream?after=N&limit=50 every 200ms, append new events to log table with fade-in, stop when running=false
  - `pollDashboard()` — GET /api/dashboard every 500ms, update sensor gauge values/colors, update KPI cards, update hazard severity panel, show/hide halt banner, update rig status in sidebar
  - Navigation click handlers — filter coordination log table by event type category (all, hazard+halt, HITL)
  - Hazard severity click handlers — filter log by severity level
  - Event type color mapping — each CoordinationEventType gets a distinct chip color
  - Sensor gauge color logic — green (normal), orange (warning threshold), red (critical threshold)
  - Number formatting helpers

### Integration Test

- [x] T065 [US6] Create `DashboardEndpointIntegrationTest` in `src/test/java/com/example/drilling/api/DashboardEndpointIntegrationTest.java` — extends TestKitSupport, start simulation, poll /api/dashboard, verify sensors and KPIs update, verify static resources serve (GET / returns 200)

**Checkpoint**: Dashboard fully functional. Visual demo experience complete with real-time streaming.

---

## Phase 9: User Story 7 — Shift Summary Reporting (Priority: P3)

**Goal**: Reporting Agent compiles shift summary with accurate aggregated metrics after scenario completes.

**Independent Test**: Run scenario to completion, verify REPORT_GENERATED event with correct counts matching actual coordination log totals.

- [x] T066 [US7] Integrate ReportingMock into `ScenarioOrchestrator` — after scenario completes (all phases done), call ReportingMock.generateReport() with the full event buffer, log REPORT_GENERATED coordination event with ShiftReport payload
- [x] T067 [US7] Create `ReportingMockTest` in `src/test/java/com/example/drilling/agents/ReportingMockTest.java` — given a known list of coordination events, verify ShiftReport counts match (hazardAlerts.watch, .warning, .critical; recommendations.proposed, .approved; halts; formationTransitions), verify narrative includes key terms
- [x] T068 [US7] Add reporting assertion to `ScenarioOrchestratorTest` — verify REPORT_GENERATED event exists in final events, verify its payload counts match the actual event type counts in the full log (zero discrepancy per SC-008)

**Checkpoint**: Shift summary reporting verified. Metrics match coordination log totals exactly.

---

## Phase 10: User Story 8 — Agent Scope Enforcement (Priority: P3)

**Goal**: Agents operate within declared boundaries. Scope violations are blocked and logged.

**Independent Test**: During CRITICAL halt, verify OptimizationMock cannot produce recommendations. Verify SCOPE_VIOLATION event is logged for any boundary crossing.

- [x] T069 [US8] Add scope enforcement checks to `ScenarioOrchestrator.processTick()` — before calling each mock agent, verify the action is within the agent's declared scope. If OptimizationMock is called during WARNING/CRITICAL, log a SCOPE_VIOLATION event and skip the call. If any agent attempts an action outside its read/write boundaries (per governance table in spec), block and log.
- [x] T070 [US8] Add scope enforcement test to `ScenarioOrchestratorTest` — verify zero SCOPE_VIOLATION events during normal operation (agents stay within bounds), verify that if optimization is forced during CRITICAL (test-only path), a SCOPE_VIOLATION is logged

**Checkpoint**: Runtime governance verified. Scope boundaries enforced at system level.

---

## Phase 11: Polish & Cross-Cutting Concerns

**Purpose**: Final integration, documentation, validation

- [x] T071 [P] Update `README.md` with project overview, build/run instructions, and API examples per `specs/1-drilling-advisor/quickstart.md`
- [x] T072 [P] Update `CLAUDE.md` with project-specific build, run, and architecture notes (port, package structure, simulation architecture, key lessons from existing exxon/drilling-advisor CLAUDE.md)
- [x] T073 Run full `mvn verify` to execute all unit and integration tests
- [x] T074 Run manual quickstart validation: start service, open browser, click Start Scenario, observe full 8-phase demo, verify all acceptance criteria from spec
- [x] T075 Verify deterministic behavior (SC-010): run scenario twice, compare event sequences — same event types, same ordering, same mock payloads

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: No dependencies — start immediately
- **Phase 2 (Foundational)**: Depends on Phase 1 — BLOCKS all user stories
- **Phase 3 (US1 — Simulation Demo)**: Depends on Phase 2 — this is the MVP
- **Phase 4 (US2 — Hazard Escalation)**: Depends on Phase 3 (needs orchestrator + hazard mock)
- **Phase 5 (US3 — HITL Gates)**: Depends on Phase 3 (needs orchestrator + optimization mock)
- **Phase 6 (US4 — Hash Chain)**: Depends on Phase 3 (needs orchestrator event buffer)
- **Phase 7 (US5 — Formation Transition)**: Depends on Phase 3 (needs orchestrator + analysis mock)
- **Phase 8 (US6 — Dashboard)**: Depends on Phase 3 (needs simulation + stream API). Can be developed in parallel with Phases 4-7.
- **Phase 9 (US7 — Reporting)**: Depends on Phase 3 (needs event buffer)
- **Phase 10 (US8 — Scope Enforcement)**: Depends on Phase 3 (needs orchestrator)
- **Phase 11 (Polish)**: Depends on all desired user stories being complete

### User Story Dependencies

```
Phase 2 (Foundation) ──► Phase 3 (US1: MVP) ──┬──► Phase 4 (US2: Hazard) ──┐
                                               ├──► Phase 5 (US3: HITL)     │
                                               ├──► Phase 6 (US4: Hash)     ├──► Phase 11 (Polish)
                                               ├──► Phase 7 (US5: Formation)│
                                               ├──► Phase 8 (US6: Dashboard)│
                                               ├──► Phase 9 (US7: Reporting)│
                                               └──► Phase 10 (US8: Scope)  ─┘
```

- US1 is the only blocking prerequisite for other stories
- US2-US8 can proceed in parallel after US1 completes
- US4-US5 refine behavior already roughed in during US1 orchestrator implementation
- US6 (dashboard) is completely independent of US2-US5, US7-US8

### Within Each User Story

- Domain records/enums before entities
- Entities before orchestrator
- Orchestrator before endpoints
- Endpoints before dashboard UI
- Tests alongside or after implementation

### Parallel Opportunities

**Phase 2**: All 8 enums (T006-T013) in parallel. All 8 domain records (T014-T021) in parallel. All 4 entity types (T022-T025) in parallel.

**Phase 3**: All 5 mock agents (T032-T036) in parallel. All 3 API endpoints (T038-T040) in parallel.

**Phase 4-10**: After US1 completes, US2 through US8 can all proceed in parallel (different aspects of the orchestrator + different test files).

**Phase 8**: All 3 endpoint files (T059-T061) in parallel. Dashboard UI files (T062-T064) are sequential (CSS → HTML → JS).

---

## Parallel Example: Phase 2 (Foundational)

```
# Launch all enums in parallel:
T006: CoordinationEventType.java
T007: HazardSeverity.java
T008: HazardType.java
T009: OperationStatus.java
T010: RigStatus.java
T011: ScenarioPhase.java
T012: Decision.java
T013: ApprovalType.java

# Then launch all domain records in parallel:
T014: TelemetryReading.java
T015: CoordinationEvent.java
T016: AnalysisAssessment.java
T017: HazardAlert.java
T018: OptimizationRecommendation.java
T019: SafetyEnvelopeCheck.java
T020: HitlDecision.java
T021: ShiftReport.java

# Then launch all entity state/events in parallel:
T022: RigState.java
T023: RigEvent.java
T024: DrillingOperationState.java
T025: DrillingOperationEvent.java
```

## Parallel Example: Phase 3 (US1 — Mock Agents)

```
# Launch all mock agents in parallel:
T032: TelemetryProducer.java
T033: AnalysisMock.java
T034: HazardDetectionMock.java
T035: OptimizationMock.java
T036: ReportingMock.java
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup (T001-T005)
2. Complete Phase 2: Foundational (T006-T027)
3. Complete Phase 3: US1 — Live Simulation Demo (T028-T043)
4. **STOP and VALIDATE**: Run scenario via API, verify ~487 events, all 8 phases
5. This is a working demo even without the dashboard

### Add Dashboard (US6)

6. Complete Phase 8: US6 — Enterprise Dashboard (T059-T065)
7. **STOP and VALIDATE**: Open browser, start scenario, watch the full visual experience

### Complete All Stories

8. Complete Phases 4-5 (US2-US3): Refine hazard escalation + HITL
9. Complete Phases 6-7 (US4-US5): Hash chain + formation transition
10. Complete Phases 9-10 (US7-US8): Reporting + scope enforcement
11. Complete Phase 11: Polish

### Recommended Single-Developer Order

Phases 1 → 2 → 3 → 8 → 4 → 5 → 6 → 7 → 9 → 10 → 11

This prioritizes getting the visual demo working (US1 + US6) before refining governance details.

---

## Notes

- [P] tasks = different files, no dependencies — safe to implement in parallel
- [US?] label maps each task to its user story for traceability
- T037 (ScenarioOrchestrator) is the largest single task — it implements the core tick loop. US2-US5 refine specific aspects of this orchestrator.
- Entity command records MUST be inner records on the entity class (Akka SDK requirement)
- recordEvent on DrillingOperationEntity must NEVER be guarded on entity status
- Endpoints are per-request — ScenarioOrchestrator must be a static singleton
- persist() accepts varargs (not List) for multiple events
- All @HttpEndpoint classes need @Acl annotation
