# Quickstart: Drilling Operations Advisor

**Branch**: `1-drilling-advisor` | **Date**: 2026-03-29

## Prerequisites

- Java 21+ installed
- Maven 3.9+ installed
- Akka CLI installed with download token configured

## Build & Run

```bash
# Compile
mvn compile

# Run locally (clean registration first on Windows)
rm -f "$HOME/.akka/local/energy.conf"
mvn exec:java -Dexec.mainClass=akka.javasdk.runner.Main

# Service runs on port 9000 (default)
```

## Usage

1. Open browser to http://localhost:9000
2. The dashboard loads with empty state (sidebar, gauges at zero, empty log)
3. Click "Start Scenario" in the sidebar
4. Watch the 8-phase scenario unfold over ~10 seconds:
   - Normal operations → ROP below offset → WOB recommendation → Driller approves
   - Formation transition → Optimization pauses → Recalibration
   - Developing hazard → WATCH → WARNING → CRITICAL → **HALT**
   - Containment → Supervisor clearance → Conservative resume
5. Coordination log streams events in real time
6. KPI cards update with running totals
7. Sensor gauges animate and change color on hazard thresholds
8. Halt banner pulses red during CRITICAL containment

## API Quick Test

```bash
# Start simulation
curl -X POST http://localhost:9000/api/simulation/start

# Check status
curl http://localhost:9000/api/simulation/status

# Stream events (after index 0, limit 10)
curl "http://localhost:9000/api/simulation/stream?after=0&limit=10"

# Dashboard state
curl http://localhost:9000/api/dashboard
```

## Run Tests

```bash
# Unit tests
mvn test

# Integration tests
mvn verify
```

## Project Structure

```
src/main/java/com/example/drilling/
├── domain/         # Records, enums, sealed interfaces
├── application/    # RigEntity, DrillingOperationEntity, ScenarioOrchestrator
├── agents/         # Mock agents (Analysis, HazardDetection, Optimization, Reporting, TelemetryProducer)
└── api/            # HTTP Endpoints (Telemetry, Operation, Dashboard, HITL, Simulation, StaticResources)

src/main/resources/
├── static-resources/   # index.html, styles.css, app.js
└── application.conf    # Port, logging config

src/test/java/com/example/drilling/
├── domain/         # Unit tests for domain records
├── application/    # Entity unit tests (EventSourcedTestKit)
└── api/            # Endpoint integration tests (TestKitSupport)
```
