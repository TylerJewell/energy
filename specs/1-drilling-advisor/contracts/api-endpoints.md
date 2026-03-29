# API Endpoint Contracts: Drilling Operations Advisor

**Branch**: `1-drilling-advisor` | **Date**: 2026-03-29

## Endpoints Overview

| Endpoint | Method | Path | Purpose |
|----------|--------|------|---------|
| SimulationEndpoint | POST | /api/simulation/start | Start scenario |
| SimulationEndpoint | GET | /api/simulation/stream | Stream coordination events |
| SimulationEndpoint | GET | /api/simulation/status | Get simulation status |
| DashboardEndpoint | GET | /api/dashboard | Dashboard state (KPIs, sensors) |
| TelemetryEndpoint | POST | /api/telemetry/{rigId} | Ingest telemetry reading |
| OperationEndpoint | GET | /api/operations/{operationId} | Operation status |
| OperationEndpoint | GET | /api/operations/{operationId}/events | Full event log |
| HitlEndpoint | POST | /api/hitl/{recommendationId}/decide | Submit HITL decision |
| StaticResourcesEndpoint | GET | / | index.html |
| StaticResourcesEndpoint | GET | /styles.css | Stylesheet |
| StaticResourcesEndpoint | GET | /app.js | Application JS |
| StaticResourcesEndpoint | GET | /favicon.ico | Favicon |

---

## POST /api/simulation/start

Start the PB-2847 demo scenario.

**Request Body** (optional):
```json
{
  "speed": 90
}
```
- `speed` — Simulation speed. Default 90. Higher = faster compression.

**Response** (200 OK):
```json
{
  "operationId": "PB-2847-20260329-143200",
  "rigId": "PB-2847",
  "status": "STARTED",
  "expectedDurationMs": 10000
}
```

**Error** (409 Conflict):
```json
{
  "error": "Scenario already running"
}
```

---

## GET /api/simulation/stream?after={N}&limit={L}

Stream coordination events incrementally.

**Query Parameters**:
- `after` (required) — Event index to start after (0 for beginning)
- `limit` (optional) — Max events per batch. Default 50.

**Response** (200 OK):
```json
{
  "events": [
    {
      "eventId": "evt-001",
      "eventType": "TELEMETRY_INGESTION",
      "timestamp": "2026-03-28T14:32:15.000Z",
      "sequence": 1,
      "previousEventHash": "0000000000000000000000000000000000000000000000000000000000000000",
      "executionId": "PB-2847-20260329-143200",
      "payload": { ... }
    }
  ],
  "nextAfter": 50,
  "remaining": 37,
  "running": true
}
```

---

## GET /api/simulation/status

Get current simulation state.

**Response** (200 OK):
```json
{
  "running": true,
  "operationId": "PB-2847-20260329-143200",
  "phase": "DEVELOPING_HAZARD",
  "elapsedMs": 8200,
  "eventCount": 312,
  "tickCount": 82
}
```

---

## GET /api/dashboard

Aggregated dashboard state for UI polling.

**Response** (200 OK):
```json
{
  "rigId": "PB-2847",
  "phase": "DEVELOPING_HAZARD",
  "phaseName": "Developing Hazard",
  "operationStatus": "IN_PROGRESS",
  "measuredDepth": 10247.5,
  "formation": "Wolfcamp B",

  "sensors": {
    "rop": { "value": 68, "unit": "ft/hr", "status": "normal" },
    "wob": { "value": 30000, "unit": "lbs", "status": "normal" },
    "pitVolume": { "value": 803.0, "unit": "bbl", "status": "warning" },
    "flowDelta": { "value": 13, "unit": "GPM", "status": "warning" },
    "totalGas": { "value": 78, "unit": "units", "status": "warning" },
    "standpipePressure": { "value": 3100, "unit": "psi", "status": "normal" }
  },

  "hazardSeverity": "WARNING",
  "hazardType": "KICK",

  "kpis": {
    "coordinationEvents": 312,
    "recommendationsApproved": 2,
    "recommendationsProposed": 3,
    "hazardAlerts": 3,
    "runtimeHalts": 0
  },

  "simulation": {
    "running": true,
    "elapsedMs": 8200,
    "totalEvents": 312
  }
}
```

---

## POST /api/telemetry/{rigId}

Ingest a telemetry reading (used by the TelemetryProducer mock).

**Path Parameters**:
- `rigId` — Rig identifier (e.g., "PB-2847")

**Request Body**:
```json
{
  "rigId": "PB-2847",
  "timestamp": "2026-03-28T14:32:15.000Z",
  "measuredDepth": 10247.5,
  "sensors": {
    "hookload": 185000,
    "standpipePressure": 3200,
    "rotaryTorque": 12500,
    "rotaryRpm": 120,
    "wob": 25000,
    "pumpRate": 650,
    "flowRateIn": 650,
    "flowRateOut": 652,
    "pitVolume": 802.3,
    "mudWeightIn": 10.2,
    "mudWeightOut": 10.2,
    "totalGas": 45,
    "h2s": 0,
    "gammaRay": 85,
    "resistivity": 12.5,
    "rop": 78.5,
    "blockPosition": 42.1,
    "annularPressure": 1850,
    "inclination": 89.2,
    "azimuth": 275.0
  }
}
```

**Response** (200 OK):
```json
{
  "status": "accepted",
  "telemetryCount": 42
}
```

---

## GET /api/operations/{operationId}

Get operation status and summary.

**Response** (200 OK):
```json
{
  "operationId": "PB-2847-20260329-143200",
  "rigId": "PB-2847",
  "status": "IN_PROGRESS",
  "eventCount": 312,
  "hazardSeverity": "WARNING",
  "lastEventHash": "a3f2b8c1..."
}
```

---

## GET /api/operations/{operationId}/events

Full coordination event log.

**Response** (200 OK):
```json
{
  "operationId": "PB-2847-20260329-143200",
  "events": [ ... ],
  "totalCount": 487
}
```

---

## POST /api/hitl/{recommendationId}/decide

Submit a HITL approval/rejection/modification (used by the simulated driller).

**Request Body**:
```json
{
  "decision": "APPROVED",
  "approverIdentity": "driller-jsmith",
  "reviewDurationSeconds": 45,
  "modificationDetails": null
}
```

**Response** (200 OK):
```json
{
  "status": "recorded",
  "rubberStampFlag": false
}
```

---

## Static Resources

| Route | File | Content-Type |
|-------|------|-------------|
| GET / | index.html | text/html |
| GET /styles.css | styles.css | text/css |
| GET /app.js | app.js | application/javascript |
| GET /favicon.ico | favicon.ico | image/x-icon |
