/* VERIGATE — 03 developer portal page script (split from the single-file prototype) */
// -------------------------------------------------------------------------
// 5. VIEW 03: DEVELOPER PORTAL (6 FULL SUB-VIEWS)
// -------------------------------------------------------------------------
function switchPortalTab(tab) {
  ['overview', 'reports', 'keys', 'docs', 'sandbox', 'settings'].forEach(t => {
    const panel = document.getElementById(`portal-${t}`);
    const btn = document.getElementById(`ptab-${t}`);
    if (t === tab) {
      panel.classList.remove('hidden');
      btn.classList.remove('bg-surface', 'text-ink');
      btn.classList.add('bg-ink', 'text-white');
    } else {
      panel.classList.add('hidden');
      btn.classList.remove('bg-ink', 'text-white');
      btn.classList.add('bg-surface', 'text-ink');
    }
  });
}

// 3-1: Telemetry Time Range & Audit Log Filter
const telemetrySnapshots = {
  '24H': {
    calls: '1,588',
    delta: '▲ +14.2% vs 어제',
    latency: '34ms',
    blocked: '3',
    points: '0,105 70,92 140,98 210,65 280,72 350,42 420,48 500,25'
  },
  '7D': {
    calls: '11,420',
    delta: '▲ +22.8% vs 지난주',
    latency: '36ms',
    blocked: '19',
    points: '0,112 70,88 140,74 210,80 280,55 350,48 420,32 500,20'
  },
  '30D': {
    calls: '48,910',
    delta: '▲ +61.5% 월간 성장',
    latency: '38ms',
    blocked: '74',
    points: '0,116 70,102 140,86 210,70 280,62 350,45 420,38 500,18'
  }
};

function setTelemetryRange(range) {
  ['24H', '7D', '30D'].forEach(r => {
    const btn = document.getElementById(`range-${r}`);
    if (r === range) {
      btn.className = 'px-3 py-1.5 bg-ink text-white font-bold cursor-pointer';
    } else {
      btn.className = 'px-3 py-1.5 text-ink hover:bg-surfaceAlt cursor-pointer';
    }
  });
  const snap = telemetrySnapshots[range];
  document.getElementById('kpi-total-calls').textContent = snap.calls;
  document.getElementById('kpi-calls-delta').textContent = snap.delta;
  document.getElementById('kpi-latency').textContent = snap.latency;
  document.getElementById('kpi-blocked').textContent = snap.blocked;
  document.getElementById('traffic-polyline').setAttribute('points', snap.points);
}

let auditLogs = [
  { time: '10:24:11', endpoint: 'POST /v1/domain/inspect', key: 'vg_live_98a1...', verdict: '200 OK (VERIFIED)', type: '200', latency: '34ms' },
  { time: '10:21:08', endpoint: 'POST /v1/webhook/verify', key: 'vg_live_98a1...', verdict: '200 OK (HMAC_VALID)', type: '200', latency: '16ms' },
  { time: '10:19:44', endpoint: 'POST /v1/secret/scan', key: 'vg_live_98a1...', verdict: '200 OK (1 LEAK FOUND)', type: '200', latency: '29ms' },
  { time: '10:15:12', endpoint: 'POST /v1/reliability/probe', key: 'vg_test_44c2...', verdict: '422 SSRF_TARGET_BLOCKED', type: 'BLOCKED', latency: '3ms' },
  { time: '10:08:50', endpoint: 'POST /v1/sentinel/events', key: 'vg_live_98a1...', verdict: '201 INCIDENT_CREATED', type: '200', latency: '41ms' },
  { time: '09:58:02', endpoint: 'POST /v1/security/evaluate', key: 'vg_old_1102...', verdict: '401 KEY_REVOKED', type: 'BLOCKED', latency: '2ms' }
];

function filterAuditLogs() {
  const query = document.getElementById('audit-search-input').value.toLowerCase();
  const statusFilter = document.getElementById('audit-status-filter').value;
  const tbody = document.getElementById('audit-log-tbody');

  const filtered = auditLogs.filter(log => {
    const matchesQuery = log.endpoint.toLowerCase().includes(query) || log.key.toLowerCase().includes(query) || log.verdict.toLowerCase().includes(query);
    const matchesStatus = statusFilter === 'ALL' || log.type === statusFilter;
    return matchesQuery && matchesStatus;
  });

  tbody.innerHTML = filtered.map(log => {
    const colorClass = log.type === 'BLOCKED' ? 'text-crimsonErr font-bold' : 'text-emeraldOp font-semibold';
    return `
      <tr>
        <td class="py-2 px-3 text-inkMuted">${log.time}</td>
        <td class="py-2 px-3 font-semibold text-ink">${log.endpoint}</td>
        <td class="py-2 px-3">${log.key}</td>
        <td class="py-2 px-3 ${colorClass}">${log.verdict}</td>
        <td class="py-2 px-3">${log.latency}</td>
      </tr>
    `;
  }).join('');
}

// 3-2: Module Inspection Reports Workbench
function switchReportTab(rep) {
  ['domain', 'reliability', 'sentinel'].forEach(r => {
    const panel = document.getElementById(`report-panel-${r}`);
    const btn = document.getElementById(`rep-tab-${r}`);
    if (r === rep) {
      panel.classList.remove('hidden');
      btn.className = 'px-3 py-1.5 bg-ink text-white font-bold cursor-pointer';
    } else {
      panel.classList.add('hidden');
      btn.className = 'px-3 py-1.5 text-ink hover:bg-surfaceAlt cursor-pointer';
    }
  });
}

const domainReportsData = {
  acme: {
    cards: [
      { label: 'OVERALL SECURITY GRADE', value: 'A (92/100)', sub: '프로덕션 결제 게이트웨이 기준 충족', color: 'text-emeraldOp' },
      { label: 'TLS CERTIFICATE', value: 'TLSv1.3 · 78일 남음', sub: 'Issuer: DigiCert Global G2', color: 'text-ink' },
      { label: 'EMAIL & DNS AUTH', value: 'SPF + DMARC (reject)', sub: 'CAA 레코드 미설정 (권장)', color: 'text-amberWarn' }
    ],
    headers: [
      { name: 'Strict-Transport-Security (HSTS)', status: 'PASS', detail: 'max-age=63072000; includeSubDomains; preload' },
      { name: 'Content-Security-Policy (CSP)', status: 'PASS', detail: "default-src 'self'; frame-ancestors 'none'" },
      { name: 'X-Content-Type-Options', status: 'PASS', detail: 'nosniff' },
      { name: 'DNS CAA Record', status: 'WARN', detail: '인증서 발급 기관 제한 CAA 레코드가 누락되었습니다.' }
    ]
  },
  staging: {
    cards: [
      { label: 'OVERALL SECURITY GRADE', value: 'B (74/100)', sub: '인증서 갱신 및 헤더 보완 필요', color: 'text-amberWarn' },
      { label: 'TLS CERTIFICATE', value: 'TLSv1.3 · 9일 남음', sub: '⚠ 만료 임박 (Let’s Encrypt R3)', color: 'text-crimsonErr' },
      { label: 'EMAIL & DNS AUTH', value: 'SPF만 설정됨', sub: 'DMARC 정책 미적용', color: 'text-amberWarn' }
    ],
    headers: [
      { name: 'Strict-Transport-Security (HSTS)', status: 'PASS', detail: 'max-age=31536000' },
      { name: 'Content-Security-Policy (CSP)', status: 'FAIL', detail: 'CSP 헤더가 응답에 포함되지 않았습니다.' },
      { name: 'X-Frame-Options', status: 'PASS', detail: 'DENY' },
      { name: 'TLS Expiry Threshold (< 14d)', status: 'FAIL', detail: '인증서 유효기간이 9일 남았습니다. 자동 갱신 점검 필요.' }
    ]
  }
};

function renderDomainReport() {
  const key = document.getElementById('domain-report-select').value;
  const data = domainReportsData[key];
  document.getElementById('domain-report-cards').innerHTML = data.cards.map(c => `
    <div class="p-4 bg-surfaceAlt border border-borderLight">
      <div class="font-mono text-[11px] text-inkMuted">${c.label}</div>
      <div class="font-display text-xl font-bold ${c.color} mt-1">${c.value}</div>
      <div class="font-mono text-[11px] text-inkMuted mt-1">${c.sub}</div>
    </div>
  `).join('');

  document.getElementById('domain-headers-list').innerHTML = data.headers.map(h => {
    const badge = h.status === 'PASS'
      ? '<span class="px-2 py-0.5 bg-emeraldOp/15 text-emeraldOp border border-emeraldOp font-bold">PASS</span>'
      : h.status === 'WARN'
        ? '<span class="px-2 py-0.5 bg-amberWarn/15 text-amberWarn border border-amberWarn font-bold">WARN</span>'
        : '<span class="px-2 py-0.5 bg-crimsonErr/15 text-crimsonErr border border-crimsonErr font-bold">FAIL</span>';
    return `
      <div class="p-3 flex items-center justify-between gap-2">
        <div>
          <div class="font-bold text-ink">${h.name}</div>
          <div class="text-[11px] text-inkMuted mt-0.5">${h.detail}</div>
        </div>
        <div class="shrink-0">${badge}</div>
      </div>
    `;
  }).join('');
}

let sentinelIncidents = [
  { id: 'INC-9012', severity: 'CRITICAL', title: '동일 IP(203.0.113.42)에서 1분간 24회 인증 실패 급증', rule: 'RULE_AUTH_BRUTE_FORCE', status: 'OPEN' },
  { id: 'INC-9009', severity: 'HIGH', title: 'CI 파이프라인 로그에서 AWS Secret Key 패턴 탐지', rule: 'RULE_SECRET_AWS_KEY', status: 'INVESTIGATING' },
  { id: 'INC-9004', severity: 'MEDIUM', title: 'Webhook 타임스탬프 허용 오차(300s) 초과 요청 반복', rule: 'RULE_WEBHOOK_REPLAY', status: 'RESOLVED' }
];

function renderSentinelIncidents() {
  const container = document.getElementById('sentinel-incidents-list');
  container.innerHTML = sentinelIncidents.map((inc, idx) => {
    const sevClass = inc.severity === 'CRITICAL' ? 'bg-crimsonErr text-white' : inc.severity === 'HIGH' ? 'bg-signal text-white' : 'bg-amberWarn text-white';
    const stClass = inc.status === 'OPEN' ? 'border-crimsonErr text-crimsonErr' : inc.status === 'INVESTIGATING' ? 'border-amberWarn text-amberWarn' : 'border-emeraldOp text-emeraldOp';
    return `
      <div class="p-4 bg-surfaceAlt border border-borderLight flex flex-col sm:flex-row sm:items-center justify-between gap-3 font-mono text-xs">
        <div class="space-y-1">
          <div class="flex items-center gap-2">
            <span class="px-1.5 py-0.5 font-bold text-[10px] ${sevClass}">${inc.severity}</span>
            <span class="font-sans text-sm font-semibold text-ink mt-1">${inc.id}</span>
            <span class="text-inkMuted">· ${inc.rule}</span>
          </div>
          <div class="font-sans text-sm font-semibold text-ink">${inc.title}</div>
        </div>
        <button onclick="cycleIncidentStatus(${idx})" class="px-3 py-1.5 bg-surface border ${stClass} font-bold cursor-pointer shrink-0">
          STATUS: ${inc.status} ↻
        </button>
      </div>
    `;
  }).join('');
}

function cycleIncidentStatus(idx) {
  const order = ['OPEN', 'INVESTIGATING', 'RESOLVED'];
  const cur = sentinelIncidents[idx].status;
  const next = order[(order.indexOf(cur) + 1) % order.length];
  sentinelIncidents[idx].status = next;
  renderSentinelIncidents();
  showToast(`인시던트 ${sentinelIncidents[idx].id} 상태가 ${next}로 변경되었습니다.`);
}


// -------------------------------------------------------------------------
// 6. OPENAPI DOCS, SANDBOX, TENANT SETTINGS & ROADMAP HELPERS
// -------------------------------------------------------------------------
const docEndpointsData = {
  domain: {
    scope: 'SCOPE: domain:inspect',
    title: '도메인 TLS/DNS 보안 진단',
    desc: '대상 도메인의 SSL/TLS 인증서 유효기간, 암호화 스위트 및 이메일 보안 레코드(SPF, DMARC)를 검증합니다.',
    params: [
      { name: 'domain', type: 'string (required)', desc: '검사할 공인 도메인 (예: checkout.acme-pay.kr)' },
      { name: 'checkHeaders', type: 'boolean', desc: 'HSTS/CSP/X-Frame-Options 헤더 점검 여부' }
    ],
    snippets: {
      curl: `curl -X POST https://api.verigate.io/v1/domain/inspect \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -H "Content-Type: application/json" \\
  -d '{"domain":"checkout.acme-pay.kr","checkHeaders":true}'`,
      java: `RestClient client = RestClient.create("https://api.verigate.io/v1");
var res = client.post()
  .uri("/domain/inspect")
  .header("X-API-Key", "vg_live_98a1f04e7c2b")
  .body(Map.of("domain", "checkout.acme-pay.kr", "checkHeaders", true))
  .retrieve().toEntity(String.class);`,
      ts: `const res = await fetch("https://api.verigate.io/v1/domain/inspect", {
  method: "POST",
  headers: { "X-API-Key": "vg_live_98a1f04e7c2b", "Content-Type": "application/json" },
  body: JSON.stringify({ domain: "checkout.acme-pay.kr", checkHeaders: true })
});`
    }
  },
  reliability: {
    scope: 'SCOPE: reliability:probe',
    title: '엔드포인트 가용성 · 지연 체크',
    desc: '지정된 HTTPS 엔드포인트의 응답 상태 코드와 RTT 지연 시간을 측정하고 SSRF 안전성을 검증합니다.',
    params: [
      { name: 'url', type: 'string (required)', desc: '점검할 HTTPS 엔드포인트 URL' },
      { name: 'timeoutMs', type: 'integer', desc: '연결/응답 제한 시간 (100~5000ms)' }
    ],
    snippets: {
      curl: `curl -X POST https://api.verigate.io/v1/reliability/probe \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -H "Content-Type: application/json" \\
  -d '{"url":"https://api.acme-pay.kr/health","timeoutMs":2500}'`,
      java: `var res = restClient.post().uri("/reliability/probe")
  .header("X-API-Key", "vg_live_98a1f04e7c2b")
  .body(Map.of("url", "https://api.acme-pay.kr/health", "timeoutMs", 2500))
  .retrieve().toEntity(String.class);`,
      ts: `const res = await fetch("https://api.verigate.io/v1/reliability/probe", {
  method: "POST",
  headers: { "X-API-Key": "vg_live_98a1f04e7c2b", "Content-Type": "application/json" },
  body: JSON.stringify({ url: "https://api.acme-pay.kr/health", timeoutMs: 2500 })
});`
    }
  },
  secret: {
    scope: 'SCOPE: secret:scan',
    title: '민감정보 · 토큰 노출 스캔',
    desc: '입력 문자열이나 로그에서 API Key, 클라우드 자격증명, JWT 토큰 패턴을 탐지하고 마스킹 결과를 반환합니다.',
    params: [
      { name: 'content', type: 'string (required)', desc: '스캔할 텍스트/로그/설정 페이로드' },
      { name: 'maskOutput', type: 'boolean', desc: '탐지된 문자열 마스킹 반환 여부' }
    ],
    snippets: {
      curl: `curl -X POST https://api.verigate.io/v1/secret/scan \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -H "Content-Type: application/json" \\
  -d '{"content":"AWS_SECRET=wJalrXUtnFEMI/K7MDENG/bPxRfiCY","maskOutput":true}'`,
      java: `var res = restClient.post().uri("/secret/scan")
  .header("X-API-Key", "vg_live_98a1f04e7c2b")
  .body(Map.of("content", payload, "maskOutput", true))
  .retrieve().toEntity(String.class);`,
      ts: `const res = await fetch("https://api.verigate.io/v1/secret/scan", {
  method: "POST",
  headers: { "X-API-Key": "vg_live_98a1f04e7c2b", "Content-Type": "application/json" },
  body: JSON.stringify({ content: payload, maskOutput: true })
});`
    }
  },
  webhook: {
    scope: 'SCOPE: webhook:verify',
    title: '웹훅 HMAC 서명 및 Replay 방어',
    desc: '수신 웹훅의 서명 무결성과 타임스탬프 허용 오차(300s), 중복 Nonce 여부를 검증합니다.',
    params: [
      { name: 'provider', type: 'string (required)', desc: '웹훅 발신자 식별자' },
      { name: 'timestamp', type: 'integer (required)', desc: 'Unix Epoch 초 단위 타임스탬프' },
      { name: 'nonce', type: 'string (required)', desc: '중복 재전송 방지용 고유 Nonce' },
      { name: 'signature', type: 'string (required)', desc: 'HMAC-SHA256 서명 값' }
    ],
    snippets: {
      curl: `curl -X POST https://api.verigate.io/v1/webhook/verify \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -H "Content-Type: application/json" \\
  -d '{"provider":"pg-core","timestamp":1796606520,"nonce":"nce_8812a","signature":"sha256=8f94b1..."}'`,
      java: `var res = restClient.post().uri("/webhook/verify")
  .header("X-API-Key", "vg_live_98a1f04e7c2b")
  .body(payloadMap).retrieve().toEntity(String.class);`,
      ts: `const res = await fetch("https://api.verigate.io/v1/webhook/verify", {
  method: "POST",
  headers: { "X-API-Key": "vg_live_98a1f04e7c2b", "Content-Type": "application/json" },
  body: JSON.stringify(payload)
});`
    }
  },
  sentinel: {
    scope: 'SCOPE: sentinel:write',
    title: 'SentinelOps 보안 이벤트 수집',
    desc: '외부 시스템에서 발생한 보안 이벤트를 수집하고 룰 엔진으로 위협 심각도를 판정합니다.',
    params: [
      { name: 'eventType', type: 'string (required)', desc: '이벤트 유형 (예: BRUTE_FORCE_LOGIN)' },
      { name: 'sourceIp', type: 'string (required)', desc: '출발지 IP 주소' },
      { name: 'count', type: 'integer', desc: '집계 발생 횟수' }
    ],
    snippets: {
      curl: `curl -X POST https://api.verigate.io/v1/sentinel/events \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -H "Content-Type: application/json" \\
  -d '{"eventType":"BRUTE_FORCE_LOGIN","sourceIp":"203.0.113.42","count":24}'`,
      java: `var res = restClient.post().uri("/sentinel/events")
  .header("X-API-Key", "vg_live_98a1f04e7c2b")
  .body(eventDto).retrieve().toEntity(String.class);`,
      ts: `const res = await fetch("https://api.verigate.io/v1/sentinel/events", {
  method: "POST",
  headers: { "X-API-Key": "vg_live_98a1f04e7c2b", "Content-Type": "application/json" },
  body: JSON.stringify(eventPayload)
});`
    }
  },
  security: {
    scope: 'SCOPE: security:eval',
    title: '보안 정책 준수 여부 평가',
    desc: '요청 컨텍스트나 설정 스냅샷을 기준으로 테넌트 보안 정책 위반 여부를 평가합니다.',
    params: [
      { name: 'policySet', type: 'string (required)', desc: '평가할 정책 세트 ID' },
      { name: 'context', type: 'object (required)', desc: '평가 대상 속성 맵' }
    ],
    snippets: {
      curl: `curl -X POST https://api.verigate.io/v1/security/evaluate \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -H "Content-Type: application/json" \\
  -d '{"policySet":"baseline-v1","context":{"tlsMinVersion":"TLSv1.3","mfaEnforced":true}}'`,
      java: `var res = restClient.post().uri("/security/evaluate")
  .header("X-API-Key", "vg_live_98a1f04e7c2b")
  .body(evalRequest).retrieve().toEntity(String.class);`,
      ts: `const res = await fetch("https://api.verigate.io/v1/security/evaluate", {
  method: "POST",
  headers: { "X-API-Key": "vg_live_98a1f04e7c2b", "Content-Type": "application/json" },
  body: JSON.stringify(evalRequest)
});`
    }
  }
};

let currentDocEndpoint = 'domain';
let currentDocLang = 'curl';

function selectDocEndpoint(ep) {
  currentDocEndpoint = ep;
  ['domain', 'reliability', 'secret', 'webhook', 'sentinel', 'security'].forEach(k => {
    const btn = document.getElementById(`doc-btn-${k}`);
    if (!btn) return;
    if (k === ep) {
      btn.className = 'doc-nav-btn w-full p-3 text-left bg-ink text-white font-bold cursor-pointer';
    } else {
      btn.className = 'doc-nav-btn w-full p-3 text-left hover:bg-surfaceAlt cursor-pointer';
    }
  });

  const data = docEndpointsData[ep] || docEndpointsData.domain;
  document.getElementById('doc-scope-badge').textContent = data.scope;
  document.getElementById('doc-title').textContent = data.title;
  document.getElementById('doc-desc').textContent = data.desc;
  document.getElementById('doc-params-list').innerHTML = data.params.map(p => `
    <div class="p-2 bg-surfaceAlt border border-borderLight">
      <div class="font-bold text-ink">${p.name} <span class="text-signal font-normal">(${p.type})</span></div>
      <div class="text-[11px] text-inkMuted mt-0.5">${p.desc}</div>
    </div>
  `).join('');

  updateDocSnippetView();
}

function setDocLang(lang) {
  currentDocLang = lang;
  ['curl', 'java', 'ts'].forEach(l => {
    const btn = document.getElementById(`doc-lang-${l}`);
    if (!btn) return;
    if (l === lang) {
      btn.className = 'px-2 py-0.5 bg-signal text-white cursor-pointer';
    } else {
      btn.className = 'px-2 py-0.5 bg-white/10 text-slate-300 hover:text-white cursor-pointer';
    }
  });
  updateDocSnippetView();
}

function updateDocSnippetView() {
  const data = docEndpointsData[currentDocEndpoint] || docEndpointsData.domain;
  document.getElementById('doc-code-snippet').textContent = data.snippets[currentDocLang] || data.snippets.curl;
}

function copyDocSnippet() {
  copyText(document.getElementById('doc-code-snippet').textContent, `${currentDocLang.toUpperCase()} 코드 스니펫`);
}

const sandboxPresets = {
  domain: JSON.stringify({ domain: 'checkout.acme-pay.kr', checkHeaders: true }, null, 2),
  reliability: JSON.stringify({ url: 'https://api.acme-pay.kr/health', timeoutMs: 2500 }, null, 2),
  secret: JSON.stringify({ content: 'AWS_SECRET=wJalrXUtnFEMI/K7MDENG/bPxRfiCY', maskOutput: true }, null, 2),
  webhook: JSON.stringify({ provider: 'pg-core', timestamp: 1796606520, nonce: 'nce_8812a', signature: 'sha256=8f94b1a0c2' }, null, 2),
  sentinel: JSON.stringify({ eventType: 'BRUTE_FORCE_LOGIN', sourceIp: '203.0.113.42', count: 24 }, null, 2),
  security: JSON.stringify({ policySet: 'baseline-v1', context: { tlsMinVersion: 'TLSv1.3', mfaEnforced: true } }, null, 2)
};

const scopeByEndpoint = {
  domain: 'domain:inspect',
  reliability: 'reliability:probe',
  secret: 'secret:scan',
  webhook: 'webhook:verify',
  sentinel: 'sentinel:write',
  security: 'security:eval'
};

function loadSandboxPreset() {
  const ep = document.getElementById('sandbox-endpoint-select').value;
  document.getElementById('sandbox-req-body').value = sandboxPresets[ep] || sandboxPresets.domain;
  document.getElementById('sandbox-res-body').textContent = JSON.stringify({
    ready: true,
    endpoint: `/v1/${ep}`,
    tenantId: sessionState.tenantId,
    note: 'Execute Request 버튼을 눌러 실제 키 상태/스코프/SSRF 검증을 실행하세요.'
  }, null, 2);
}

function executeSandboxRequest() {
  const ep = document.getElementById('sandbox-endpoint-select').value;
  const selectedKeyId = document.getElementById('sandbox-key-select').value;
  const rawBody = document.getElementById('sandbox-req-body').value;
  const keyObj = apiKeys.find(k => k.id === selectedKeyId) || apiKeys[0];
  const badge = document.getElementById('sandbox-status-badge');
  const resBody = document.getElementById('sandbox-res-body');
  const nowTime = new Date().toTimeString().split(' ')[0];

  if (!keyObj || keyObj.status === 'REVOKED') {
    badge.textContent = '401 KEY_REVOKED (2ms)';
    badge.className = 'text-rose-400 font-bold';
    resBody.textContent = JSON.stringify({
      error: 'AUTH_001',
      message: '폐기되었거나 유효하지 않은 API Key입니다.',
      keyPrefix: keyObj ? keyObj.prefix : 'unknown',
      tenantId: sessionState.tenantId
    }, null, 2);
    auditLogs.unshift({ time: nowTime, endpoint: `POST /v1/${ep}`, key: keyObj ? keyObj.prefix : 'vg_revoked...', verdict: '401 KEY_REVOKED', type: 'BLOCKED', latency: '2ms' });
    filterAuditLogs();
    showToast('폐기된 API Key 요청이 401로 차단되었습니다.', 'error');
    return;
  }

  // 만료된 API Key는 기존 서버 인증 정책과 동일하게 401로 처리한다.
  if (getApiKeyStatus(keyObj) === 'EXPIRED') {
    badge.textContent = '401 KEY_EXPIRED';
    badge.className = 'text-rose-400 font-bold';

    resBody.textContent = JSON.stringify({
      error: 'KEY_EXPIRED',
      message: '만료된 API Key입니다.',
      keyPrefix: keyObj.prefix,
      tenantId: sessionState.tenantId
    }, null, 2);

    // 샌드박스의 감사 로그 목록에 만료 키 차단 결과를 기록한다.
    auditLogs.unshift({
      time: nowTime,
      endpoint: `POST /v1/${ep}`,
      key: keyObj.prefix,
      verdict: '401 KEY_EXPIRED',
      type: 'BLOCKED',
      latency: '-'
    });

    filterAuditLogs();
    showToast('만료된 API Key 요청이 401로 차단되었습니다.', 'error');
    return;
  }

  const requiredScope = scopeByEndpoint[ep];
  if (!keyObj.scopes.includes(requiredScope)) {
    badge.textContent = '403 INSUFFICIENT_SCOPE (4ms)';
    badge.className = 'text-rose-400 font-bold';
    resBody.textContent = JSON.stringify({
      error: 'AUTH_403',
      message: `현재 키(${keyObj.prefix})에는 '${requiredScope}' 스코프가 없습니다.`,
      grantedScopes: keyObj.scopes
    }, null, 2);
    auditLogs.unshift({ time: nowTime, endpoint: `POST /v1/${ep}`, key: keyObj.prefix, verdict: '403 INSUFFICIENT_SCOPE', type: 'BLOCKED', latency: '4ms' });
    filterAuditLogs();
    showToast(`스코프 [${requiredScope}] 부족으로 403 차단되었습니다.`, 'error');
    return;
  }

  const lowerBody = rawBody.toLowerCase();
  if (lowerBody.includes('169.254.') || lowerBody.includes('127.0.0.1') || lowerBody.includes('localhost') || lowerBody.includes('10.0.')) {
    badge.textContent = '422 SSRF_TARGET_BLOCKED (3ms)';
    badge.className = 'text-rose-400 font-bold';
    resBody.textContent = JSON.stringify({
      error: 'SSRF_422',
      message: '내부망/메타데이터 주소 대상 요청은 SSRF 방어 필터에 의해 차단되었습니다.',
      blockedBy: 'SsrfGuardFilter'
    }, null, 2);
    auditLogs.unshift({ time: nowTime, endpoint: `POST /v1/${ep}`, key: keyObj.prefix, verdict: '422 SSRF_TARGET_BLOCKED', type: 'BLOCKED', latency: '3ms' });
    filterAuditLogs();
    showToast('SSRF 위험 대상 입력이 422로 차단되었습니다.', 'error');
    return;
  }

  badge.textContent = '200 OK (31ms)';
  badge.className = 'text-emerald-400 font-bold';
  resBody.textContent = JSON.stringify({
    status: 'VERIFIED',
    module: ep,
    tenantId: sessionState.tenantId,
    keyPrefix: keyObj.prefix,
    latencyMs: 31,
    result: {
      passed: true,
      riskScore: ep === 'secret' ? 85 : 14,
      evaluatedAt: new Date().toISOString()
    }
  }, null, 2);

  auditLogs.unshift({ time: nowTime, endpoint: `POST /v1/${ep}`, key: keyObj.prefix, verdict: '200 OK (VERIFIED)', type: '200', latency: '31ms' });
  filterAuditLogs();
  showToast(`POST /v1/${ep} 호출 성공 (200 OK · 31ms)`);
}

let allowedCidrs = ['203.0.113.0/24', '198.51.100.14/32'];

function renderCidrRules() {
  const list = document.getElementById('cidr-list');
  if (!list) return;
  list.innerHTML = allowedCidrs.map((cidr, idx) => `
    <div class="flex items-center justify-between px-3 py-2 bg-surface border border-borderLight">
      <span class="font-bold text-ink">${cidr}</span>
      <button onclick="removeCidrRule(${idx})" class="text-crimsonErr font-bold cursor-pointer">삭제</button>
    </div>
  `).join('');
}

function addCidrRule() {
  const input = document.getElementById('cidr-input');
  const val = input.value.trim();
  if (!val) {
    showToast('허용할 CIDR 또는 IP 주소를 입력하세요.', 'error');
    return;
  }
  allowedCidrs.push(val);
  input.value = '';
  renderCidrRules();
  pushAdminAudit('ADD_IP_ALLOWLIST', `${sessionState.orgName}: ${val}`);
  showToast(`IP 허용목록에 [${val}]가 추가되었습니다.`);
}

function removeCidrRule(idx) {
  const removed = allowedCidrs[idx];
  allowedCidrs.splice(idx, 1);
  renderCidrRules();
  showToast(`IP 허용목록에서 [${removed}]가 제거되었습니다.`);
}

function rotateWebhookSecret() {
  const rand = Array.from({ length: 22 }, () => Math.floor(Math.random() * 16).toString(16)).join('');
  const nextSecret = `whsec_live_${rand}`;
  document.getElementById('webhook-secret-input').value = nextSecret;
  pushAdminAudit('ROTATE_WEBHOOK_SECRET', sessionState.orgName);
  showToast('새 웹훅 HMAC 서명 시크릿이 발급되었습니다.');
}

window.addEventListener('DOMContentLoaded', () => {
  filterAuditLogs();
  renderDomainReport();
  renderSentinelIncidents();
  selectDocEndpoint('domain');
  loadSandboxPreset();
  renderCidrRules();
  loadApiKeys().then(() => {
    // deep links: /portal?tab=sandbox&module=secret  (used by the landing page cards)
    const q = new URLSearchParams(location.search);
    const tab = q.get('tab');
    if (tab) switchPortalTab(tab);
    if (tab === 'sandbox' && q.get('module')) {
      document.getElementById('sandbox-endpoint-select').value = q.get('module');
      loadSandboxPreset();
    }
    if (VG.flash.newKey) showIssuedKey(VG.flash.newKey);
  });
});
