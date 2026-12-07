/* VERIGATE — 01 brand & landing page script (split from the single-file prototype) */
// -------------------------------------------------------------------------
// 3. VIEW 01: LANDING HERO SAMPLES & 6 MODULES CARDS
// -------------------------------------------------------------------------
const heroSamples = {
  domain: {
    meta: '// RESPONSE (200 OK · 38ms)',
    req: `curl -X POST https://api.verigate.io/v1/domain/inspect \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -d '{"domain": "checkout.acme-pay.kr"}'`,
    res: `{
  "status": "VERIFIED_WITH_WARNINGS",
  "tls": { "version": "TLSv1.3", "daysRemaining": 78 },
  "dns": { "spf": true, "dmarc": "p=reject", "caa": false },
  "riskScore": 18
}`
  },
  secret: {
    meta: '// RESPONSE (200 OK · 29ms)',
    req: `curl -X POST https://api.verigate.io/v1/secret/scan \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -d '{"content": "AWS_SECRET=wJalrXUtnFEMI/K7MDENG/bPxRfiCY"}'`,
    res: `{
  "leaksDetected": 1,
  "findings": [
{
  "type": "AWS_SECRET_ACCESS_KEY",
  "severity": "CRITICAL",
  "maskedPreview": "wJal********************RfiCY"
}
  ]
}`
  },
  webhook: {
    meta: '// RESPONSE (200 OK · 14ms)',
    req: `curl -X POST https://api.verigate.io/v1/webhook/verify \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -d '{"provider": "pg-core", "timestamp": 1796606520, "signature": "sha256=8f94..."}'`,
    res: `{
  "verified": true,
  "replayProtection": "UNIQUE_NONCE_ACCEPTED",
  "clockSkewSeconds": 2
}`
  },
  sentinel: {
    meta: '// RESPONSE (201 CREATED · 41ms)',
    req: `curl -X POST https://api.verigate.io/v1/sentinel/events \\
  -H "X-API-Key: vg_live_98a1f04e7c2b" \\
  -d '{"eventType": "BRUTE_FORCE_LOGIN", "sourceIp": "203.0.113.42", "count": 24}'`,
    res: `{
  "incidentId": "inc_vg_9012",
  "severity": "CRITICAL",
  "matchedRule": "RULE_AUTH_RATE_SPIKE",
  "action": "IP_TEMP_QUARANTINE"
}`
  }
};

function setHeroSample(key) {
  document.getElementById('hero-req-code').textContent = heroSamples[key].req;
  document.getElementById('hero-res-code').textContent = heroSamples[key].res;
  document.getElementById('hero-res-meta').textContent = heroSamples[key].meta;

  ['domain', 'secret', 'webhook', 'sentinel'].forEach(k => {
    const btn = document.getElementById(`hero-tab-${k}`);
    if (k === key) {
      btn.className = 'px-2 py-0.5 font-mono text-[10px] bg-signal text-white font-semibold cursor-pointer';
    } else {
      btn.className = 'px-2 py-0.5 font-mono text-[10px] bg-white/10 text-slate-300 hover:text-white cursor-pointer';
    }
  });
}

const modulesCatalog = [
  {
    id: 'domain',
    code: 'MOD-01 · MVP',
    badgeClass: 'bg-ink text-white',
    status: '● ACTIVE',
    statusClass: 'text-emeraldOp',
    title: 'Domain Security Inspector',
    koTitle: '도메인 보안 · TLS/DNS 인증서 진단 API',
    desc: 'TLS 인증서 만료일 및 암호화 스위트, SPF/DKIM/DMARC 레코드, 보안 헤더 구성을 단일 호출로 점검하고 리스크 점수를 산출합니다.',
    endpoint: 'POST /v1/domain/inspect',
    owner: 'OWNER: C'
  },
  {
    id: 'reliability',
    code: 'MOD-02 · MVP',
    badgeClass: 'bg-ink text-white',
    status: '● ACTIVE',
    statusClass: 'text-emeraldOp',
    title: 'API Reliability Monitor',
    koTitle: '엔드포인트 헬스 · 성능 체크 API',
    desc: '주요 엔드포인트의 가용성, 응답 지연 시간(TTFB), 상태 코드 이상 징후를 검증하고 임계치 초과 시 인시던트 알림을 트리거합니다.',
    endpoint: 'POST /v1/reliability/probe',
    owner: 'OWNER: C'
  },
  {
    id: 'secret',
    code: 'MOD-03 · MVP',
    badgeClass: 'bg-ink text-white',
    status: '● ACTIVE',
    statusClass: 'text-emeraldOp',
    title: 'Secret Leak Detector',
    koTitle: '민감정보 · 토큰 노출 스캔 API',
    desc: '코드 스니펫, 로그, 빌드 산출물 내 AWS 키, JWT, DB 커넥션 스트링 패턴을 정규식 및 엔트로피 기반으로 탐지하여 마스킹 결과를 반환합니다.',
    endpoint: 'POST /v1/secret/scan',
    owner: 'OWNER: D'
  },
  {
    id: 'webhook',
    code: 'MOD-04 · MVP',
    badgeClass: 'bg-ink text-white',
    status: '● ACTIVE',
    statusClass: 'text-emeraldOp',
    title: 'Webhook Security Gateway',
    koTitle: '웹훅 서명 · 재전송(Replay) 방어 API',
    desc: '수신 웹훅의 HMAC-SHA256 서명 무결성과 타임스탬프 허용 오차를 검증하여 Replay Attack을 차단하고 정규화 이벤트 포맷으로 변환합니다.',
    endpoint: 'POST /v1/webhook/verify',
    owner: 'OWNER: D'
  },
  {
    id: 'sentinel',
    code: 'MOD-05 · BETA',
    badgeClass: 'bg-signal text-white',
    status: '◐ NEXORA CORE',
    statusClass: 'text-amberWarn',
    title: 'SentinelOps Engine',
    koTitle: '보안 이벤트 수집 · 이상 탐지 API',
    desc: '애플리케이션 보안 이벤트 로그를 수집하고 Rule 기반 탐지 및 이상 행위 분석을 수행해 인시던트 생성과 자동 완화 액션을 연동합니다.',
    endpoint: 'POST /v1/sentinel/events',
    owner: 'OWNER: B'
  },
  {
    id: 'security',
    code: 'MOD-06 · BETA',
    badgeClass: 'bg-signal text-white',
    status: '◐ NEXORA CORE',
    statusClass: 'text-amberWarn',
    title: 'Security Policy & Audit',
    koTitle: '보안 정책 평가 · 감사 추적 API',
    desc: '조직별 보안 컴플라이언스 정책 준수 여부를 평가하고, 모든 API 접근 및 정책 변경 이력을 변조 방지 감사 로그로 기록·조회합니다.',
    endpoint: 'POST /v1/security/evaluate',
    owner: 'OWNER: B'
  }
];

function renderLandingModules() {
  const grid = document.getElementById('landing-modules-grid');
  grid.innerHTML = modulesCatalog.map(m => `
    <div class="bg-surface border border-borderLight p-5 shadow-card flex flex-col justify-between hover:border-signal transition-colors">
      <div>
        <div class="flex items-center justify-between font-mono text-xs mb-3">
          <span class="font-mono text-xs font-bold px-2 py-0.5 ${m.badgeClass}">${m.code}</span>
          <span class="font-mono text-xs ${m.statusClass} font-semibold">${m.status}</span>
        </div>
        <h3 class="text-lg font-bold text-ink">${m.title}</h3>
        <p class="text-xs text-inkMuted mt-0.5 mb-2.5">${m.koTitle}</p>
        <p class="text-sm text-inkMuted leading-relaxed">${m.desc}</p>
      </div>
      <div class="mt-4 pt-3 border-t border-borderLight flex items-center justify-between font-mono text-xs">
        <div class="mt-4 pt-3 border-t border-borderLight flex items-center justify-between font-mono text-xs">
          <span class="text-ink font-semibold">${m.endpoint}</span>
          <span class="text-inkMuted">${m.owner}</span>
        </div>
        <button onclick="openPortalSubView('sandbox', '${m.id}')" class="w-full py-2 bg-surfaceAlt hover:bg-ink hover:text-white border border-borderLight font-mono text-xs font-semibold transition-colors cursor-pointer">
          Try in Sandbox →
        </button>
      </div>
    </div>
  `).join('');
}

window.addEventListener('DOMContentLoaded', () => {
  setHeroSample('domain');
  renderLandingModules();
});
