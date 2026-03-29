// Drilling Advisor — Dashboard Application
let streamAfter = 0;
let streamTimer = null;
let dashboardTimer = null;
let activeFilter = 'all';
let severityFilter = null;
let allEvents = [];

function startScenario() {
  const btn = document.getElementById('btnStart');
  btn.disabled = true;
  btn.textContent = 'Running...';
  streamAfter = 0;
  allEvents = [];
  document.getElementById('logBody').innerHTML = '';

  fetch('/api/simulation/start', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ speed: 90 })
  })
  .then(r => r.json())
  .then(data => {
    streamTimer = setInterval(pollStream, 200);
    dashboardTimer = setInterval(pollDashboard, 500);
  })
  .catch(err => {
    btn.disabled = false;
    btn.textContent = 'Start Scenario';
    console.error('Start failed:', err);
  });
}

function pollStream() {
  fetch(`/api/simulation/stream?after=${streamAfter}&limit=50`)
    .then(r => r.json())
    .then(data => {
      if (data.events && data.events.length > 0) {
        data.events.forEach(e => {
          allEvents.push(e);
          appendLogRow(e);
        });
        streamAfter = data.nextAfter;
      }
      if (!data.running) {
        clearInterval(streamTimer);
        clearInterval(dashboardTimer);
        document.getElementById('btnStart').disabled = false;
        document.getElementById('btnStart').textContent = 'Start Scenario';
        pollDashboard(); // Final update
      }
    })
    .catch(err => console.error('Stream error:', err));
}

// Only touch the DOM when the value actually changed
function setText(id, value) {
  const el = document.getElementById(id);
  if (el && el.textContent !== value) el.textContent = value;
}

function pollDashboard() {
  fetch('/api/dashboard/')
    .then(r => r.json())
    .then(data => {
      requestAnimationFrame(() => {
        // KPIs — only update if changed
        setText('kpiEvents', String(data.kpis?.coordinationEvents || 0));
        setText('kpiApproved', String(data.kpis?.recommendationsApproved || 0));
        setText('kpiProposed', (data.kpis?.recommendationsProposed || 0) + ' proposed');
        setText('kpiHazards', String(data.kpis?.hazardAlerts || 0));
        setText('kpiHalts', String(data.kpis?.runtimeHalts || 0));

        // Rig status
        setText('depth', (data.measuredDepth || 0).toFixed(1) + ' ft');
        setText('formation', data.formation || '\u2014');
        setText('telemetryCount', (data.kpis?.coordinationEvents || 0) + ' events');

        // Phase badge
        const badge = document.getElementById('phaseBadge');
        const phaseName = data.phaseName || data.phase || 'IDLE';
        const phaseClassName = 'phase-badge ' + phaseClass(data.phase);
        if (badge.textContent !== phaseName) badge.textContent = phaseName;
        if (badge.className !== phaseClassName) badge.className = phaseClassName;

        // Halt banner
        const banner = document.getElementById('haltBanner');
        if (data.operationStatus === 'HALTED' || data.hazardSeverity === 'CRITICAL') {
          banner.classList.add('visible');
        } else {
          banner.classList.remove('visible');
        }

        // Sensors
        if (data.sensors) {
          updateSensor('rop', data.sensors.rop, 100);
          updateSensor('wob', data.sensors.wob, 40000);
          updateSensor('pitVolume', data.sensors.pitVolume, 810);
          updateSensor('flowDelta', data.sensors.flowDelta, 20);
          updateSensor('totalGas', data.sensors.totalGas, 200);
          updateSensor('standpipePressure', data.sensors.standpipePressure, 4000);
        }

        // Hazard levels
        updateHazardPanel(data.hazardSeverity || 'NORMAL');
      });
    })
    .catch(err => console.error('Dashboard error:', err));
}

function updateSensor(id, sensor, maxVal) {
  if (!sensor) return;
  const el = document.getElementById('gauge-' + id);
  if (!el) return;
  const valEl = el.querySelector('.sensor-value');
  const valStr = String(sensor.value);
  if (valEl.textContent !== valStr) valEl.textContent = valStr;
  const pct = Math.min(100, Math.max(0, (sensor.value / maxVal) * 100));
  const fill = el.querySelector('.sensor-bar-fill');
  fill.style.width = pct + '%';
  const cls = 'sensor-bar-fill' + (sensor.status === 'critical' ? ' critical' : sensor.status === 'warning' ? ' warning' : '');
  if (fill.className !== cls) fill.className = cls;
}

function updateHazardPanel(severity) {
  document.querySelectorAll('.hazard-level').forEach(el => {
    el.classList.remove('active');
    el.querySelector('.hazard-dot').classList.remove('glow');
  });
  const active = document.querySelector(`.hazard-level[data-severity="${severity}"]`);
  if (active) {
    active.classList.add('active');
    active.querySelector('.hazard-dot').classList.add('glow');
  }
  // Also highlight all lower severities
  const levels = ['NORMAL', 'WATCH', 'WARNING', 'CRITICAL'];
  const idx = levels.indexOf(severity);
  for (let i = 0; i <= idx; i++) {
    const el = document.querySelector(`.hazard-level[data-severity="${levels[i]}"]`);
    if (el) el.querySelector('.hazard-dot').classList.add('glow');
  }
}

function buildRow(event, animate) {
  const tr = document.createElement('tr');
  if (animate) tr.classList.add('new-row');
  const payload = tryParsePayload(event.payload);
  const detail = extractDetail(event.eventType, payload);
  tr.innerHTML = `
    <td>${event.sequence}</td>
    <td><span class="event-chip ${event.eventType}">${formatEventType(event.eventType)}</span></td>
    <td>${detail}</td>
    <td>${formatTime(event.timestamp)}</td>
  `;
  return tr;
}

function appendLogRow(event) {
  if (!shouldShow(event)) return;
  const tbody = document.getElementById('logBody');
  tbody.appendChild(buildRow(event, true));
  // Auto-scroll
  const container = tbody.closest('.log-table-container');
  container.scrollTop = container.scrollHeight;
}

function shouldShow(event) {
  if (severityFilter) {
    if (event.eventType !== 'HAZARD_DETECTION') return false;
    const payload = tryParsePayload(event.payload);
    return payload.severity === severityFilter;
  }
  if (activeFilter === 'all') return true;
  if (activeFilter === 'log') return true;
  if (activeFilter === 'hazard') return ['HAZARD_DETECTION', 'HALT', 'HALT_CLEARANCE'].includes(event.eventType);
  if (activeFilter === 'hitl') return ['HITL_GATE', 'HITL_DECISION', 'OPTIMIZATION_EXECUTED'].includes(event.eventType);
  return true;
}

function refilterLog() {
  const tbody = document.getElementById('logBody');
  const frag = document.createDocumentFragment();
  allEvents.forEach(e => {
    if (shouldShow(e)) frag.appendChild(buildRow(e, false));
  });
  tbody.replaceChildren(frag);
}

// Navigation
document.querySelectorAll('.nav-item').forEach(item => {
  item.addEventListener('click', () => {
    document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
    item.classList.add('active');
    activeFilter = item.dataset.filter;
    severityFilter = null;
    refilterLog();
  });
});

function filterBySeverity(sev) {
  severityFilter = severityFilter === sev ? null : sev;
  refilterLog();
}

function tryParsePayload(p) {
  try { return typeof p === 'string' ? JSON.parse(p) : p; }
  catch { return {}; }
}

function extractDetail(type, p) {
  switch (type) {
    case 'TELEMETRY_INGESTION': return `Depth: ${p.depth?.toFixed(1) || '—'} ft | ROP: ${p.rop || '—'} ft/hr`;
    case 'ANALYSIS_ASSESSMENT': return truncate(p.gapAnalysis || `ROP: ${p.ropActual} | MSE: ${p.mse}`, 90);
    case 'HAZARD_DETECTION': return `<strong>${p.severity}</strong> — ${truncate(p.narrative || p.hazardType, 70)}`;
    case 'OPTIMIZATION_RECOMMENDATION': return `${p.parameter}: ${p.currentValue} → ${p.recommendedValue} (${p.changePct > 0 ? '+' : ''}${p.changePct}%)`;
    case 'HITL_GATE': return `Awaiting ${p.approverRoleRequired} approval`;
    case 'HITL_DECISION': return `${p.decision} by ${p.approverIdentity} (${p.reviewDurationSeconds}s)${p.rubberStampFlag ? ' ⚠ RUBBER STAMP' : ''}`;
    case 'OPTIMIZATION_EXECUTED': return `${p.parameter} set to ${p.newValue}`;
    case 'HALT': return `<strong>RUNTIME HALT</strong> — ${p.hazardType} ${p.severity}`;
    case 'HALT_CLEARANCE': return `Cleared by ${p.supervisorIdentity}: ${truncate(p.justification, 60)}`;
    case 'FORMATION_TRANSITION': return `${p.previousFormation} → ${p.newFormation} at ${p.measuredDepth?.toFixed(0)} ft`;
    case 'SCOPE_VIOLATION': return `${p.violatingAgent}: ${p.boundaryViolated}`;
    case 'REPORT_GENERATED': return truncate(p.narrative || 'Shift summary generated', 80);
    default: return '';
  }
}

function formatEventType(type) {
  return type.replace(/_/g, ' ');
}

function formatTime(ts) {
  if (!ts) return '';
  const d = new Date(ts);
  return d.toLocaleTimeString('en-US', { hour12: false, hour: '2-digit', minute: '2-digit', second: '2-digit' });
}

function truncate(s, len) {
  if (!s) return '';
  return s.length > len ? s.substring(0, len) + '...' : s;
}

function phaseClass(phase) {
  if (!phase) return 'normal';
  if (phase.includes('HAZARD') || phase.includes('KICK') || phase.includes('CONTAINMENT')) return 'critical';
  if (phase.includes('TRANSITION')) return 'transition';
  if (phase.includes('CLEARANCE')) return 'warning';
  return 'normal';
}
