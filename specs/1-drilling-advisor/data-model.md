# Data Model: Autonomous Drilling Operations Advisor

**Branch**: `1-drilling-advisor` | **Date**: 2026-03-29

## Entities

### RigEntity (Event Sourced Entity)

**Component ID**: `"rig"`
**Entity Key**: `rigId` (e.g., "PB-2847")
**Purpose**: Persists telemetry readings as events, maintains current sensor state and rolling windows.

#### State: `RigState`

| Field | Type | Description |
|-------|------|-------------|
| rigId | String | Rig identifier |
| latestReading | TelemetryReading | Most recent sensor snapshot |
| measuredDepth | double | Current measured depth (ft) |
| formation | String | Current geological formation |
| status | RigStatus | IDLE, DRILLING, SHUT_IN |
| telemetryCount | int | Total readings received |
| recentReadings | List\<TelemetryReading\> | Rolling window for trend analysis (last N readings) |

#### Events: `RigEvent` (sealed interface)

| Event | TypeName | Key Fields |
|-------|----------|------------|
| TelemetryReceived | "telemetry-received" | reading: TelemetryReading |
| SensorAnomalyDetected | "sensor-anomaly" | sensorName: String, anomalyType: String, value: double |

#### Commands

| Command | Input | Output | Notes |
|---------|-------|--------|-------|
| ingestTelemetry | IngestTelemetryCommand(TelemetryReading) | Done | Validates, persists TelemetryReceived |
| getState | (none) | RigState | Returns current state |

---

### DrillingOperationEntity (Event Sourced Entity)

**Component ID**: `"drilling-operation"`
**Entity Key**: `operationId` (timestamped, e.g., "PB-2847-20260329-143200")
**Purpose**: Persists all coordination events as an immutable audit trail with hash chain.

#### State: `DrillingOperationState`

| Field | Type | Description |
|-------|------|-------------|
| operationId | String | Unique operation identifier |
| rigId | String | Associated rig |
| status | OperationStatus | IN_PROGRESS, HALTED, COMPLETED |
| eventCount | int | Total coordination events recorded |
| lastEventHash | String | SHA-256 hash of most recent event (for chain) |
| hazardSeverity | HazardSeverity | Current hazard level: NORMAL, WATCH, WARNING, CRITICAL |
| activeRecommendationId | String | Currently pending recommendation (null if none) |
| haltReason | String | Reason for halt (null if not halted) |

#### Events: `DrillingOperationEvent` (sealed interface)

| Event | TypeName | Key Fields |
|-------|----------|------------|
| CoordinationEventRecorded | "coordination-event-recorded" | coordinationEvent: CoordinationEvent |
| OperationStarted | "operation-started" | rigId: String, startTime: Instant |
| OperationHalted | "operation-halted" | reason: String, hazardType: String |
| OperationResumed | "operation-resumed" | clearedBy: String, justification: String |
| OperationCompleted | "operation-completed" | endTime: Instant |

#### Commands

| Command | Input | Output | Notes |
|---------|-------|--------|-------|
| startOperation | StartOperationCommand(rigId) | Done | Sets status IN_PROGRESS |
| recordEvent | RecordEventCommand(CoordinationEvent) | Done | Persists; NEVER guarded on status |
| haltOperation | HaltCommand(reason, hazardType) | Done | Sets status HALTED |
| resumeOperation | ResumeCommand(clearedBy, justification) | Done | Sets status IN_PROGRESS |
| completeOperation | (none) | Done | Sets status COMPLETED |
| getState | (none) | DrillingOperationState | Returns current state |

---

## Domain Records

### TelemetryReading

| Field | Type | Description |
|-------|------|-------------|
| rigId | String | Rig identifier |
| timestamp | Instant | Reading timestamp |
| measuredDepth | double | Current depth (ft) |
| hookload | double | Hookload (lbs) |
| standpipePressure | double | Standpipe pressure (psi) |
| rotaryTorque | double | Rotary torque (ft-lbs) |
| rotaryRpm | double | Rotary RPM |
| wob | double | Weight on bit (lbs) |
| pumpRate | double | Pump rate (GPM) |
| flowRateIn | double | Flow rate in (GPM) |
| flowRateOut | double | Flow rate out (GPM) |
| pitVolume | double | Pit volume (bbl) |
| mudWeightIn | double | Mud weight in (ppg) |
| mudWeightOut | double | Mud weight out (ppg) |
| totalGas | double | Total gas (units) |
| h2s | double | H2S (ppm) |
| gammaRay | double | Gamma ray (API) |
| resistivity | double | Resistivity (ohm-m) |
| rop | double | Rate of penetration (ft/hr) |
| blockPosition | double | Block position (ft) |
| annularPressure | double | Annular pressure (psi) |
| inclination | double | Inclination (degrees) |
| azimuth | double | Azimuth (degrees) |

### CoordinationEvent

| Field | Type | Description |
|-------|------|-------------|
| eventId | String | Unique event ID (UUID) |
| eventType | CoordinationEventType | One of 12 event types |
| timestamp | Instant | Event timestamp (sub-second) |
| previousEventHash | String | SHA-256 hash of prior event |
| executionId | String | Groups events by operation |
| sequence | int | Sequential event number |
| payload | String | JSON-encoded event-specific data |

### AnalysisAssessment

| Field | Type | Description |
|-------|------|-------------|
| ropActual | double | Measured ROP |
| ropPredicted | Double | Predicted ROP (nullable during transition) |
| mse | double | Mechanical Specific Energy |
| efficiencyScore | Double | 0.0-1.0 (nullable during transition) |
| formation | String | Current formation name |
| dysfunctionFlags | List\<String\> | Active dysfunction indicators |
| gapAnalysis | String | Human-readable analysis |

### HazardAlert

| Field | Type | Description |
|-------|------|-------------|
| hazardType | HazardType | KICK, LOST_CIRCULATION, STUCK_PIPE, WELLBORE_INSTABILITY, EQUIPMENT_FAILURE, H2S |
| severity | HazardSeverity | WATCH, WARNING, CRITICAL |
| confidence | double | 0.0-1.0 confidence score |
| indicators | List\<String\> | Active indicator descriptions |
| sensorSnapshot | Map\<String, Double\> | Key sensor values at detection |
| narrative | String | Human-readable explanation |
| recommendedResponse | String | Suggested action (nullable, present for CRITICAL) |

### OptimizationRecommendation

| Field | Type | Description |
|-------|------|-------------|
| recommendationId | String | Unique ID |
| parameter | String | WOB, RPM, FLOW_RATE, MUD_WEIGHT, TRIPPING_SPEED |
| currentValue | double | Current operating value |
| recommendedValue | double | Proposed value |
| changePct | double | Percentage change |
| expectedRopImprovement | double | Expected ROP improvement (%) |
| rationale | String | Explanation with offset well references |
| safetyEnvelopeCheck | SafetyEnvelopeCheck | Within envelope, margin details |
| requiredApproval | ApprovalType | DRILLER, DRILLER_AND_MUD_ENGINEER, DRILLER_AND_DD |

### SafetyEnvelopeCheck

| Field | Type | Description |
|-------|------|-------------|
| withinEnvelope | boolean | True if within safety limits |
| fractureGradientMargin | String | Margin description (nullable) |

### HitlDecision

| Field | Type | Description |
|-------|------|-------------|
| recommendationId | String | Reference to recommendation |
| decision | Decision | APPROVED, REJECTED, MODIFIED |
| approverIdentity | String | Who approved |
| reviewDurationSeconds | int | Time spent reviewing |
| modificationDetails | String | If modified, what changed (nullable) |
| rubberStampFlag | boolean | True if review < minimum threshold |

### ShiftReport

| Field | Type | Description |
|-------|------|-------------|
| reportType | String | SHIFT_SUMMARY |
| period | String | ISO 8601 interval |
| footageDrilled | double | Total footage (ft) |
| averageRop | double | Average ROP (ft/hr) |
| nptMinutes | int | Non-productive time |
| recommendations | RecommendationCounts | proposed, approved, rejected, modified |
| hazardAlerts | HazardAlertCounts | watch, warning, critical counts |
| halts | int | Number of runtime halts |
| haltDurationMinutes | int | Total halt time |
| formationTransitions | int | Number of transitions |
| narrative | String | Human-readable summary |

---

## Enums

### CoordinationEventType
TELEMETRY_INGESTION, ANALYSIS_ASSESSMENT, HAZARD_DETECTION, OPTIMIZATION_RECOMMENDATION, HITL_GATE, HITL_DECISION, OPTIMIZATION_EXECUTED, HALT, HALT_CLEARANCE, SCOPE_VIOLATION, FORMATION_TRANSITION, REPORT_GENERATED

### HazardSeverity
NORMAL, WATCH, WARNING, CRITICAL

### HazardType
KICK, LOST_CIRCULATION, STUCK_PIPE, WELLBORE_INSTABILITY, EQUIPMENT_FAILURE, H2S

### OperationStatus
IN_PROGRESS, HALTED, COMPLETED

### RigStatus
IDLE, DRILLING, SHUT_IN

### ScenarioPhase
NORMAL_OPS, POST_OPTIMIZATION, FORMATION_TRANSITION, NEW_FORMATION_STABLE, DEVELOPING_HAZARD, KICK_INDICATORS, CONTAINMENT, CLEARANCE_RESUME

### Decision
APPROVED, REJECTED, MODIFIED

### ApprovalType
DRILLER, DRILLER_AND_MUD_ENGINEER, DRILLER_AND_DD

---

## State Transitions

### OperationStatus

```
         startOperation
  (none) ──────────────► IN_PROGRESS
                              │
                    haltOperation │ resumeOperation
                              ▼        ▲
                           HALTED ─────┘
                              │
                    completeOperation
          IN_PROGRESS ──────────────► COMPLETED
```

### HazardSeverity (within a scenario run)

```
  NORMAL ──► WATCH ──► WARNING ──► CRITICAL
                                      │
                          clearance   │
                              ▼       │
                           NORMAL ◄───┘
```

### RigStatus

```
  IDLE ──► DRILLING ──► SHUT_IN ──► DRILLING ──► IDLE
              │                         ▲
              └─────────────────────────┘
```
