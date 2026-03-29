# Research: Autonomous Drilling Operations Advisor

**Branch**: `1-drilling-advisor` | **Date**: 2026-03-29

## Decision 1: Akka Component Mapping for Multi-Agent Architecture

**Decision**: Map each drilling agent to in-memory deterministic mock classes (not Akka Agent components), orchestrated by a ScenarioOrchestrator using ScheduledExecutorService. Use Event Sourced Entities for the Rig (telemetry persistence) and Drilling Operation (coordination log). Use static singletons for shared orchestrator state.

**Rationale**: The spec requires deterministic mock agent intelligence with no LLM calls. Akka SDK Agents are designed for LLM integration (`effects().systemMessage().userMessage().thenReply()`), which is unnecessary overhead for pre-scripted mock responses. The agents are simple function interfaces `(input, phase) -> output` that run synchronously within the orchestrator tick loop. The real Akka value is in the Event Sourced Entities (durable event log, telemetry persistence) and HTTP Endpoints (API + static dashboard).

**Alternatives considered**:
- Akka Agent components with TestModelProvider mocks — Adds framework complexity for no benefit; agents don't need LLM, session memory, or tool calling
- Akka Workflow for orchestration — Workflows are for long-running processes with compensation; the scenario is a tight synchronous loop with no failure recovery needs
- Akka Consumers subscribing to entity events — Would add async complexity; the orchestrator already has direct access to agent outputs within the tick loop

## Decision 2: Event Sourced Entity Design

**Decision**: Two Event Sourced Entities:
1. **RigEntity** (keyed by rigId) — persists TelemetryReceived events, maintains current sensor state + rolling windows
2. **DrillingOperationEntity** (keyed by operationId) — persists all coordination events (12 types), maintains operation status and event count

**Rationale**: Separation of concerns — telemetry is high-frequency raw data, coordination events are the governance audit trail. Different access patterns: telemetry is queried for current state, coordination events are streamed sequentially. The RigEntity state is small (latest values + windows), while the DrillingOperationEntity accumulates hundreds of events.

**Alternatives considered**:
- Single entity for everything — Would violate single responsibility; telemetry and coordination have different lifecycles
- Key Value Entity for rig state — Loses the event history needed for rolling windows and replay
- Separate entity per event type — Over-decomposition; the coordination log is a single sequential chain

## Decision 3: Hash Chain Implementation

**Decision**: Compute SHA-256 hash of each coordination event's payload + metadata, store as `previousEventHash` on the next event. Hash computation happens in the ScenarioOrchestrator before persisting to the DrillingOperationEntity. Use Java's `MessageDigest` (standard library, no external dependency).

**Rationale**: The hash chain must be sequential and deterministic. Computing in the orchestrator (which processes ticks sequentially) guarantees ordering. No external dependency needed — `java.security.MessageDigest` provides SHA-256.

**Alternatives considered**:
- Hash computation in the entity event handler — Entity event handlers should be side-effect free; hash computation is a derivation, not a side effect, but it requires the previous hash which adds complexity to the entity state
- External library (Bouncy Castle) — Unnecessary; standard library SHA-256 is sufficient

## Decision 4: Web Dashboard Architecture

**Decision**: Single-page HTML/CSS/JS application served as static resources from `src/main/resources/static-resources/`. Three files: `index.html`, `styles.css`, `app.js`. Dark enterprise theme following the Akka Console Design System color tokens and component patterns. Vanilla JS with polling (no React/build tooling).

**Rationale**: The spec calls for a self-contained demo with no separate frontend build. The Akka SDK supports static resource serving via `HttpResponses.staticResource()`. The dashboard is presentation-only (no forms, no complex state management) — vanilla JS with fetch-based polling is sufficient. The Akka Console Design System's color tokens and layout patterns can be implemented directly in CSS without the HeroUI component library.

**Alternatives considered**:
- React + Vite build — Adds build complexity and a separate dev server; the spec says "No separate frontend build or deployment is needed for the demo"
- Server-Sent Events (SSE) — Would reduce polling overhead but adds complexity; 200ms polling with 50-event batches is simple and sufficient for a 10-second demo
- WebSocket — Same trade-off as SSE; unnecessary for a short demo

## Decision 5: Simulation Speed and Timing

**Decision**: Default speed=90 with configurable tick interval. `simulatedSecondsPerTick = 900 / targetTicks` where `targetTicks = targetWallMs / tickIntervalMs`. Tick interval of 100ms, target wall time of ~10 seconds. Phase transitions driven by elapsed simulated time.

**Rationale**: Proven approach from the existing exxon/drilling-advisor implementation. The speed parameter controls compression ratio — speed=90 means 900 simulated seconds (15 minutes) compressed into ~100 ticks over ~10 seconds. Each tick advances simulated time and agents react to the current phase.

**Alternatives considered**:
- Event-count-based phases — Less realistic; phases should correspond to simulated time ranges, not arbitrary event counts
- Real-time (1:1) — 15 minutes is too long for a demo

## Decision 6: Event Streaming to Browser

**Decision**: In-memory CopyOnWriteArrayList buffer in a static singleton ScenarioOrchestrator. Browser polls `GET /api/simulation/stream?after=N&limit=50` every 200ms. Dashboard state (KPIs, sensors) polled via `GET /api/dashboard` every 500ms. Polling stops when `running: false`.

**Rationale**: Simple, proven pattern from existing implementation. CopyOnWriteArrayList is thread-safe for concurrent read/write. The buffer lives for the duration of one scenario run. The `after=N` parameter enables incremental delivery without duplicate processing.

**Alternatives considered**:
- Akka View for event projection — Adds async latency (view update lag); direct in-memory buffer is faster for a demo
- Event store query — Would couple the browser to the entity's event journal; the buffer provides a clean API boundary

## Decision 7: Endpoint Structure

**Decision**: Six HTTP endpoints:
1. `TelemetryEndpoint` — POST /api/telemetry/{rigId} (ingestion)
2. `OperationEndpoint` — GET /api/operations/{operationId} (status, events)
3. `DashboardEndpoint` — GET /api/dashboard (KPIs, sensors, status)
4. `HitlEndpoint` — POST /api/hitl/{recommendationId}/approve (HITL decisions)
5. `SimulationEndpoint` — POST /api/simulation/start, GET /api/simulation/stream
6. `StaticResourcesEndpoint` — GET /, /styles.css, /app.js, /favicon.ico

**Rationale**: Each endpoint has a clear single responsibility. The SimulationEndpoint controls the demo lifecycle. The DashboardEndpoint aggregates state for the UI (avoiding multiple browser requests per poll). Static resources use explicit routes per file for reliability.

**Alternatives considered**:
- Single monolithic endpoint — Violates single responsibility
- Wildcard static resource route (`/**`) — Less reliable; explicit routes per file is the proven pattern

## Decision 8: Package Structure

**Decision**:
```
com.example.drilling/
├── domain/         # Records, enums, sealed interfaces (no Akka deps)
├── application/    # Event Sourced Entities, ScenarioOrchestrator
├── agents/         # Mock agent implementations (AgentMock interface)
└── api/            # HTTP Endpoints
```

**Rationale**: Follows the Akka SDK standard package structure (domain/application/api) with an additional `agents/` package for the mock implementations. Domain objects are pure Java records with no framework dependencies, enabling isolated testing. The `agents/` package is separate from `application/` because the mocks are domain-specific logic, not Akka components.

**Alternatives considered**:
- Putting mocks in domain/ — They're not pure domain objects; they have behavioral logic tied to scenario phases
- Putting mocks in application/ — Would mix Akka components with non-Akka classes; cleaner to separate
