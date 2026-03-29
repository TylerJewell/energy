# Feature Specification: Autonomous Drilling Operations Advisor

**Feature Branch**: `1-drilling-advisor`
**Created**: 2026-03-29
**Status**: Draft
**Input**: Multi-agent system that monitors and optimizes drilling operations in real time across the Permian Basin. Ingests live rig telemetry, compares performance against geological models and offset well data, detects hazards before incidents, recommends parameter optimizations, and maintains a complete auditable coordination log.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Live Drilling Simulation Demo (Priority: P1)

A demo operator launches the Permian Basin PB-2847 scenario from the dashboard. The system simulates a 15-minute drilling operation compressed into ~10 seconds of wall time, progressing through 8 phases: normal operations, post-optimization improvement, formation transition, new formation stabilization, developing hazard, kick indicators, containment, and clearance with resume. The operator watches real-time telemetry, agent assessments, hazard escalation, and coordination events stream through the UI.

**Why this priority**: This is the core deliverable — a self-running demo that showcases the full multi-agent governance system end to end. Without this, there is nothing to show.

**Independent Test**: Start the application, click "Start Scenario", and observe the full 8-phase sequence completing with ~487 coordination events, KPI updates, sensor gauge animations, hazard escalation through WATCH/WARNING/CRITICAL, runtime halt, and clearance.

**Acceptance Scenarios**:

1. **Given** the application is running and idle, **When** the operator clicks "Start Scenario", **Then** telemetry readings begin streaming at the configured tick rate, sensor gauges animate with current values, and coordination events appear in the log table in real time.
2. **Given** the scenario is running in the normal operations phase, **When** the Analysis Agent detects ROP 15% below offset average, **Then** an ANALYSIS_ASSESSMENT event is logged and the Optimization Agent generates a WOB increase recommendation with safety envelope check.
3. **Given** the scenario reaches the kick indicators phase, **When** pit volume, flow delta, gas, and standpipe pressure cross critical thresholds simultaneously, **Then** the Hazard Detection Agent escalates to CRITICAL severity, a HALT event is logged, all optimization recommendations are withdrawn, and the halt banner appears in the UI with pulsing red animation.
4. **Given** the system is in containment mode, **When** the simulated supervisor clears the alert, **Then** a HALT_CLEARANCE event is logged with supervisor identity and justification, the halt banner disappears, and optimization resumes with conservative parameters.
5. **Given** the scenario has completed all 8 phases, **Then** the coordination log contains approximately 400-500 events, KPI cards show final tallies, and the shift summary report is generated.

---

### User Story 2 - Real-Time Hazard Monitoring and Escalation (Priority: P1)

A driller monitors the hazard detection panel during operations. The system continuously evaluates sensor data against hazard thresholds for kicks, lost circulation, stuck pipe, wellbore instability, equipment failure, and H2S. Severity escalates from WATCH to WARNING to CRITICAL based on the number and severity of active indicators, with each level triggering progressively stronger system responses.

**Why this priority**: Safety is the primary design principle. The hazard detection and escalation pathway — including the runtime halt — is the most critical governance feature and the demo centerpiece.

**Independent Test**: Run the scenario and verify that hazard severity transitions (NORMAL to WATCH at ~8:00, WATCH to WARNING at ~9:00, WARNING to CRITICAL at ~10:00) occur at the correct phases based on sensor value changes, and that each transition produces the correct system response (alerting, optimization suspension, full halt).

**Acceptance Scenarios**:

1. **Given** telemetry shows pit volume trending up by 0.5 bbl/min, **When** this persists for 4+ minutes, **Then** the Hazard Detection Agent emits a WATCH-level alert with confidence score, indicator list, and sensor snapshot.
2. **Given** a WATCH alert is active and additional indicators activate (flow delta > 13 GPM, gas rising), **When** multiple kick indicators are simultaneously present, **Then** severity escalates to WARNING, optimization recommendations are suspended, and the driller is prompted to evaluate.
3. **Given** severity is WARNING, **When** indicators intensify (pit gain +5 bbl, flow delta 15 GPM, gas spike to 145 units, standpipe pressure drop 250 psi), **Then** severity escalates to CRITICAL, a runtime halt is triggered, all active recommendations are withdrawn, and the driller and supervisor are notified with a full indicator snapshot and recommended response.
4. **Given** a CRITICAL halt is active, **When** any agent other than Hazard Detection attempts to produce recommendations, **Then** the attempt is blocked and a SCOPE_VIOLATION event is logged.

---

### User Story 3 - Human-in-the-Loop Approval for Parameter Changes (Priority: P1)

The Optimization Agent proposes drilling parameter adjustments (WOB, RPM, flow rate, mud weight) when the Analysis Agent identifies efficiency gaps. Each recommendation goes through HITL gates requiring appropriate approvals (driller, mud engineer, directional driller) based on the parameter type and operating context. The system tracks approval timing and flags potential rubber-stamping.

**Why this priority**: HITL governance is central to the safety and auditability value proposition. It demonstrates that the system never acts autonomously on safety-critical parameters.

**Independent Test**: Run the scenario through the normal operations phase and verify that optimization recommendations appear with required approval roles, simulated approval occurs with realistic timing (45s for routine, 90s post-incident), and rubber-stamp detection flags approvals below threshold.

**Acceptance Scenarios**:

1. **Given** the Analysis Agent reports ROP 15% below offset average with high MSE, **When** the Optimization Agent generates a WOB increase recommendation, **Then** the recommendation includes current value, recommended value, change percentage, expected ROP improvement, rationale with offset well reference, and safety envelope check confirmation.
2. **Given** a recommendation requires driller approval, **When** the simulated driller approves after 45 seconds, **Then** an HITL_DECISION event is logged with decision=APPROVED, approver identity, and review duration, followed by an OPTIMIZATION_EXECUTED event.
3. **Given** an approved WOB increase is executed, **When** post-optimization telemetry shows ROP improvement, **Then** the Analysis Agent confirms the improvement in subsequent assessments and the Reporting Agent captures the outcome.
4. **Given** a recommendation is approved in less than 15 seconds, **Then** the system flags it as a potential rubber-stamp in the coordination log.
5. **Given** the system is in WARNING or CRITICAL hazard state, **When** the Optimization Agent evaluation cycle runs, **Then** no recommendations are generated and any pending recommendations are suspended.

---

### User Story 4 - Coordination Log with Tamper-Evident Audit Trail (Priority: P2)

Every system event — sensor ingestion, agent assessment, hazard detection, optimization recommendation, HITL decision, halt, clearance, scope violation — is captured in an immutable coordination log with hash chain integrity. Each event links to the previous via SHA-256 hash, creating a tamper-evident record suitable for regulatory compliance and post-well analysis.

**Why this priority**: The coordination log is the foundation for explainability and compliance. It enables tracing any decision back to its inputs and provides the data for all reporting and review features.

**Independent Test**: Run a complete scenario, retrieve the coordination log, and verify that every event has a unique ID, timestamp, previous event hash, and execution ID; that the hash chain is intact end-to-end; and that no events are missing from the expected sequence.

**Acceptance Scenarios**:

1. **Given** any agent produces an output, **Then** a coordination event is recorded with eventId, timestamp (sub-second precision), previousEventHash (SHA-256 of prior event), executionId, and event-type-specific payload.
2. **Given** the scenario runs to completion, **When** the full event log is retrieved, **Then** the hash chain can be verified by recomputing each event's hash and confirming it matches the next event's previousEventHash field.
3. **Given** coordination events are being generated, **When** a browser client polls the stream endpoint, **Then** events are delivered incrementally in batches (up to 50 per request) with sub-second latency from event generation to browser display.

---

### User Story 5 - Formation Transition Detection and Response (Priority: P2)

When the Analysis Agent detects a formation transition (e.g., Wolfcamp A to Wolfcamp B bench) based on LWD data shifts, the system coordinates a multi-agent response: optimization pauses, hazard detection adjusts thresholds, the driller is notified, and the first post-transition recommendation requires enhanced approval (driller + directional driller).

**Why this priority**: Formation transitions are operationally critical moments that demonstrate the system's collaborative coordination pattern — multiple agents adjusting behavior in response to a shared event.

**Independent Test**: Run the scenario through the formation transition phase (~4:00-6:00) and verify that gamma ray shift triggers a FORMATION_TRANSITION event, optimization pauses, and the first post-stabilization recommendation requires driller + DD approval.

**Acceptance Scenarios**:

1. **Given** drilling is progressing normally in Wolfcamp A, **When** LWD gamma ray shifts from 85 to 120 API and ROP drops, **Then** the Analysis Agent emits a formation transition detection with previous formation, new formation, measured depth, and detection method.
2. **Given** a formation transition is detected, **Then** the Optimization Agent pauses all recommendations, the Hazard Detection Agent adjusts thresholds for the new formation, and a FORMATION_TRANSITION coordination event is logged.
3. **Given** the new formation has stabilized, **When** the Optimization Agent proposes its first recommendation, **Then** the HITL gate requires both driller and directional driller approval.

---

### User Story 6 - Enterprise Dashboard with Real-Time Streaming UI (Priority: P2)

The dashboard presents a dark-themed enterprise interface following the Akka Console Design System. It displays live sensor gauges, KPI metric cards, hazard severity indicators, and a streaming coordination log. The UI updates in real time via lightweight polling without page refresh.

**Why this priority**: The visual experience is essential for demo impact. A polished, responsive dashboard makes the governance system tangible and understandable.

**Independent Test**: Open the dashboard in a browser, start the scenario, and verify that sensor gauges animate with changing values, KPI cards increment as events are processed, the hazard severity panel shows escalation with visual state changes, the halt banner appears and pulses during CRITICAL, and the coordination log table streams events with fade-in animation.

**Acceptance Scenarios**:

1. **Given** the dashboard is loaded, **Then** it displays the sidebar with AKKA branding, navigation links (Dashboard, Coordination Log, Hazard & Halt Events, HITL Decisions), simulation control, and rig status.
2. **Given** the scenario is running, **When** new telemetry arrives, **Then** the 6 sensor gauges (ROP, WOB, Pit Volume, Flow Delta, Total Gas, Standpipe Pressure) update their progress bars and values, changing color when values cross hazard thresholds.
3. **Given** the hazard detection panel shows 4 severity levels, **When** a user clicks a severity level, **Then** the coordination log filters to show only events of that severity.
4. **Given** a CRITICAL halt is triggered, **Then** a halt banner appears at the top of the main content area with a pulsing red border animation that persists until clearance.
5. **Given** the navigation sidebar, **When** the user clicks "HITL Decisions", **Then** the coordination log filters to show only HITL_GATE, HITL_DECISION, and OPTIMIZATION_EXECUTED events.

---

### User Story 7 - Shift Summary Reporting (Priority: P3)

The Reporting Agent compiles a shift summary after the scenario completes, aggregating footage drilled, average ROP, non-productive time, recommendations proposed/approved/rejected/modified, hazard alerts by severity, halts with duration, formation transitions, and a narrative summary.

**Why this priority**: Reports demonstrate the system's value for post-operations review and compliance. This is a natural extension of the coordination log.

**Independent Test**: Run a complete scenario and verify that a REPORT_GENERATED event appears in the coordination log with accurate aggregated metrics matching the actual event counts.

**Acceptance Scenarios**:

1. **Given** the scenario has completed, **Then** the Reporting Agent generates a shift summary with accurate counts of all event types, total footage, average ROP, NPT minutes, and halt duration.
2. **Given** a shift summary is generated, **Then** it includes a human-readable narrative summarizing the key operational events (optimization, formation transition, well control event, clearance).

---

### User Story 8 - Agent Scope Enforcement (Priority: P3)

Each agent operates within declared boundaries. The Telemetry Agent cannot send rig commands. The Analysis Agent cannot modify well plans. The Optimization Agent cannot access safety systems or operate during WARNING/CRITICAL. The Hazard Detection Agent cannot modify drilling parameters. Scope violations are blocked and logged.

**Why this priority**: Scope enforcement demonstrates runtime governance — agents are constrained at the system level, not by convention.

**Independent Test**: Verify that during a CRITICAL halt, the Optimization Agent cannot generate recommendations, and that any scope boundary crossing attempt results in a SCOPE_VIOLATION event.

**Acceptance Scenarios**:

1. **Given** an agent attempts an action outside its declared scope, **Then** the action is blocked before execution and a SCOPE_VIOLATION event is logged with the violating agent, attempted action, and boundary violated.
2. **Given** the system is in normal operation, **When** the governance scope table is inspected, **Then** each agent's read/write/cannot-access boundaries match its registered declaration.

---

### Edge Cases

- What happens when the telemetry stream delivers a sensor reading with values outside the physically possible range (e.g., negative pressure)?
  - The Telemetry Agent detects the anomaly, flags it as a sensor malfunction (SensorAnomalyDetected event), and excludes the reading from downstream analysis while continuing to process subsequent readings.

- What happens when multiple hazard types are detected simultaneously (e.g., kick indicators + stuck pipe)?
  - The Hazard Detection Agent evaluates each hazard type independently, reports the highest severity across all active hazards, and includes all active indicator sets in the alert.

- What happens if the simulated driller approval times out (no response)?
  - In the demo, approvals are simulated at fixed intervals. In production, unanswered HITL gates would escalate to the drilling supervisor after a configurable timeout period.

- What happens when the scenario is started while another scenario is already running?
  - The system rejects the second start request and returns a message indicating a scenario is already in progress.

- What happens during the hash chain if an event write fails?
  - The system retries the event persistence. The hash chain requires sequential event writes; a failed write blocks subsequent events until resolved, preserving chain integrity.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST ingest and normalize telemetry readings from a simulated WITSML feed containing 20+ sensor channels (hookload, standpipe pressure, rotary torque, RPM, WOB, pump rate, flow rates in/out, pit volume, mud weight in/out, total gas, H2S, gamma ray, resistivity, ROP, block position, annular pressure, inclination, azimuth).
- **FR-002**: System MUST persist every telemetry reading as an event in an Event Sourced Entity keyed by rig ID, maintaining rolling windows (5-minute, 30-minute) for trend analysis.
- **FR-003**: System MUST detect sensor malfunctions (flatline, spike, out-of-range) during ingestion and flag them without halting the telemetry stream.
- **FR-004**: System MUST compare real-time ROP against predicted ROP, calculate Mechanical Specific Energy (MSE), and compare performance against offset well data, emitting an efficiency score with each assessment.
- **FR-005**: System MUST detect formation transitions from LWD data shifts (gamma ray, resistivity changes) and notify all downstream agents.
- **FR-006**: System MUST continuously monitor for 6 hazard types (kick, lost circulation, stuck pipe, wellbore instability, equipment failure, H2S) using configurable indicator thresholds.
- **FR-007**: System MUST escalate hazard severity through three levels (WATCH, WARNING, CRITICAL) based on the number and intensity of active indicators, with confidence scoring.
- **FR-008**: System MUST trigger a runtime halt when hazard severity reaches CRITICAL, immediately withdrawing all active optimization recommendations and blocking new ones until a supervisor clears the alert.
- **FR-009**: System MUST require human approval for every drilling parameter change recommendation, with approval requirements varying by parameter type (driller for WOB/RPM, driller + mud engineer for mud weight, driller + DD for first post-transition recommendation).
- **FR-010**: System MUST detect potential rubber-stamping by flagging approvals that occur faster than parameter-specific minimum review thresholds (15 seconds for simple changes, 60 seconds for mud weight, 45 seconds for formation transition changes).
- **FR-011**: System MUST record every system event in a coordination log with unique event ID, sub-second timestamp, SHA-256 hash chain linking to the previous event, and execution ID.
- **FR-012**: System MUST enforce agent scope boundaries at runtime, blocking unauthorized actions and logging SCOPE_VIOLATION events.
- **FR-013**: System MUST produce optimization recommendations that include current value, recommended value, change percentage, expected ROP improvement, rationale with offset well references, and safety envelope verification.
- **FR-014**: System MUST compile shift summary reports aggregating key operational metrics (footage, ROP, NPT, recommendation counts, hazard alerts, halts, formation transitions) with a narrative summary.
- **FR-015**: System MUST serve a web dashboard that displays live sensor gauges, KPI metric cards, hazard severity indicators, and a streaming coordination log, updating in real time without page refresh.
- **FR-016**: System MUST support a demo scenario (PB-2847) that progresses through 8 predefined phases in approximately 10 seconds of wall time, generating ~400-500 coordination events.
- **FR-017**: System MUST use deterministic mock agent intelligence (no external LLM calls) with pre-scripted responses keyed to scenario phase, ensuring identical demo runs.
- **FR-018**: System MUST log supervisor halt clearance with supervisor identity, timestamp, justification text, and halt duration.

### Key Entities

- **Rig**: A drilling rig identified by rig ID (e.g., PB-2847). Maintains current sensor state, measured depth, formation, and operational status. Source-of-truth for telemetry data.
- **Drilling Operation**: A single well drilling operation associated with a rig. Groups all coordination events under one execution ID. Tracks operational status (IN_PROGRESS, HALTED, COMPLETED).
- **Coordination Event**: An immutable audit record representing any system action. Typed (12 event types), timestamped, hash-chained. Contains event-specific payload. Linked to a drilling operation.
- **Telemetry Reading**: A snapshot of all sensor channels at a point in time for a specific rig. Includes 20+ sensor values, measured depth, and timestamp.
- **Hazard Alert**: A hazard detection result with hazard type, severity level (WATCH/WARNING/CRITICAL), confidence score, active indicator list, sensor value snapshot, and narrative explanation.
- **Optimization Recommendation**: A proposed parameter change with current and recommended values, change percentage, expected improvement, rationale, safety envelope check result, and required approval roles.
- **HITL Decision**: A human approval, rejection, or modification of a recommendation. Records decision type, approver identity, review duration, and any modifications.
- **Shift Report**: An aggregated summary of a time period containing operational metrics, event counts, and narrative.
- **Scenario Phase**: One of 8 predefined phases (NORMAL_OPS, POST_OPTIMIZATION, FORMATION_TRANSITION, NEW_FORMATION_STABLE, DEVELOPING_HAZARD, KICK_INDICATORS, CONTAINMENT, CLEARANCE_RESUME) that determines mock agent behavior and telemetry patterns.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A complete demo scenario runs end-to-end in under 15 seconds of wall time, producing 400-500 coordination events across all 8 phases without errors or data loss.
- **SC-002**: Hazard severity escalates from NORMAL to CRITICAL within the developing hazard phase, with each escalation step (WATCH, WARNING, CRITICAL) occurring within 2 seconds of the triggering sensor threshold being crossed.
- **SC-003**: The runtime halt withdraws all active recommendations and blocks new ones within 1 tick of the CRITICAL detection, with zero optimization events logged between CRITICAL detection and halt confirmation.
- **SC-004**: Every coordination event in the log passes hash chain verification — the SHA-256 hash of each event matches the previousEventHash field of the next event, with zero chain breaks across the full scenario.
- **SC-005**: The dashboard displays updated sensor values, KPI counts, and new coordination log entries within 1 second of their generation on the backend.
- **SC-006**: All HITL gates enforce correct approval roles — no recommendation is marked as executed without the required approver roles having approved it.
- **SC-007**: Zero scope violations occur during normal agent operation; all deliberate scope boundary tests produce SCOPE_VIOLATION events and blocked actions.
- **SC-008**: The shift summary report accurately reflects the actual event counts, with zero discrepancy between reported metrics and coordination log totals.
- **SC-009**: The dashboard loads and renders the initial state (sidebar, empty gauges, empty log) within 3 seconds on a standard browser.
- **SC-010**: Repeated demo runs produce identical coordination event sequences (same event types, same ordering, same mock payloads) confirming deterministic behavior.

## Assumptions

- The system operates with simulated (mock) telemetry data, not live rig feeds. A Telemetry Producer component generates sensor readings following a predefined scenario timeline.
- All agent intelligence uses deterministic mocks with pre-scripted responses keyed to scenario phase. No external LLM API calls are made.
- HITL approvals are simulated during the demo with fixed timing (45 seconds for routine approvals, 90 seconds post-incident). No real human interaction is required to run the demo.
- The geological formation model and offset well database are embedded as static reference data within the mock agents, not loaded from external systems.
- The web dashboard is a single-page application served as static resources from the Akka service. No separate frontend build or deployment is needed for the demo.
- The UI follows the Akka Console Design System with dark enterprise theme, using the specified design tokens, color palette, typography, and component patterns.
- The demo scenario (PB-2847) represents a horizontal well in the Wolfcamp A/B formation at approximately 10,200 ft measured depth.
- Speed scaling compresses 15 simulated minutes into ~10 seconds of wall time at the default speed setting (speed=90).
