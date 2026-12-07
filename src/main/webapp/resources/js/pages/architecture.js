/* VERIGATE — 02 architecture & isolation page script (split from the single-file prototype) */
// -------------------------------------------------------------------------
// 4. VIEW 02: INTERACTIVE ARCHITECTURE & PACKET SIMULATOR
// -------------------------------------------------------------------------
const archData = {
  clients: {
    badge: 'TIER 01 · CLIENTS',
    title: 'External Developers & Clients',
    subtitle: '외부 파트너 서버, CI/CD 파이프라인, Webhook 발신 서버',
    desc: 'VERIGATE API를 소비하는 외부 시스템입니다. 모든 트래픽은 HTTPS(TLS 1.3)로 암호화되며 발급받은 API Key를 요청 헤더에 포함해야 합니다.',
    policy: '• 비인증 요청 즉시 401 Unauthorized 반환\n• 표준화된 JSON 요청/응답 계약(OpenAPI 3.1) 준수',
    endpoint: 'HTTPS POST https://api.verigate.io/v1/*',
    owner: '역할 A (개발자 포털 및 온보딩)'
  },
  gateway: {
    badge: 'TIER 02 · GATEWAY',
    title: 'API Access Layer (Gateway)',
    subtitle: '인증 · 요청 제한 · SSRF 방어 · 소유권 검증 관문',
    desc: '모든 외부 요청이 비즈니스 모듈에 도달하기 전 통과하는 단일 보안 게이트웨이입니다. 발급된 API Key의 해시값을 검증하여 요청 주체의 테넌트 컨텍스트를 확정합니다.',
    policy: '• 원문 API Key 미저장 (SHA-256 + Salt 해시 비교)\n• 외부 URL 검증 요청 시 사설 IP 대역(10.x, 127.x, 169.254.x) 원천 차단',
    endpoint: 'Header: X-API-Key: vg_live_***',
    owner: '역할 A (인증/게이트웨이/Rate Limit)'
  },
  'mod-domain': {
    badge: 'MODULE 01 · MVP',
    title: 'Domain Security Inspector',
    subtitle: 'com.verigate.domain · TLS/DNS/Header 진단',
    desc: '대상 도메인의 SSL/TLS 핸드셰이크 상태, 만료 임박 여부, SPF/DKIM/DMARC 이메일 보안 레코드 및 HTTP 보안 헤더를 검사합니다.',
    policy: '• SSRF 방어 필터를 통과한 공인 도메인만 소켓/DNS 조회 허용\n• 검사 이력은 요청 테넌트 ID로 격리 저장',
    endpoint: 'POST /v1/domain/inspect',
    owner: '역할 C (Domain & Reliability 모듈)'
  },
  'mod-reliability': {
    badge: 'MODULE 02 · MVP',
    title: 'API Reliability Monitor',
    subtitle: 'com.verigate.reliability · 엔드포인트 헬스 측정',
    desc: '고객사가 등록하거나 일회성으로 질의한 API 엔드포인트의 HTTP 가용성, 응답 지연 시간, 상태 코드 정합성을 측정합니다.',
    policy: '• 연결 타임아웃(3s) 및 응답 크기 상한 제한으로 리소스 고갈 방어\n• 테넌트별 모니터 대상 목록 완전 분리',
    endpoint: 'POST /v1/reliability/probe',
    owner: '역할 C (Domain & Reliability 모듈)'
  },
  'mod-secret': {
    badge: 'MODULE 03 · MVP',
    title: 'Secret Leak Detector',
    subtitle: 'com.verigate.secret · 민감정보 유출 스캔',
    desc: '입력된 텍스트나 로그 페이로드에서 클라우드 액세스 키, JWT, DB 비밀번호 패턴을 탐지하고 위치 및 심각도를 반환합니다.',
    policy: '• 스캔 요청 원문(Raw Payload)은 DB에 저장하지 않고 메모리 내에서 즉시 폐기\n• 탐지된 시크릿은 마스킹 처리 후 결과만 기록',
    endpoint: 'POST /v1/secret/scan',
    owner: '역할 D (Secret & Webhook 모듈)'
  },
  'mod-webhook': {
    badge: 'MODULE 04 · MVP',
    title: 'Webhook Security Gateway',
    subtitle: 'com.verigate.webhook · HMAC & Replay 방어',
    desc: '외부 결제·알림 웹훅의 HMAC-SHA256 서명을 검증하고 Redis Nonce 캐시를 활용해 5분 이상 경과하거나 중복된 재전송 공격을 차단합니다.',
    policy: '• 상수 시간(Constant-time) 서명 비교로 타이밍 공격 방어\n• 테넌트별 웹훅 시크릿 키 암호화 관리',
    endpoint: 'POST /v1/webhook/verify',
    owner: '역할 D (Secret & Webhook 모듈)'
  },
  'mod-sentinel': {
    badge: 'MODULE 05 · BETA',
    title: 'SentinelOps Engine',
    subtitle: 'com.verigate.sentinel · NEXORA 이상 탐지',
    desc: '기존 NEXORA 플랫폼의 핵심 보안 관제 로직을 외부 API 형태로 캡슐화하여, 이상 트래픽 패턴과 보안 위협 이벤트를 실시간 분석합니다.',
    policy: '• 모듈 경계 인터페이스를 통해서만 타 모듈 이벤트 수신\n• 테넌트별 탐지 룰셋 독립 적용',
    endpoint: 'POST /v1/sentinel/events',
    owner: '역할 B (NEXORA 기존 모듈 API화)'
  },
  'mod-security': {
    badge: 'MODULE 06 · BETA',
    title: 'Security Policy & Audit',
    subtitle: 'com.verigate.security · 정책 평가 & 감사',
    desc: '테넌트별 보안 기준선(Baseline) 준수 여부를 평가하고, 중요 설정 변경과 API 키 폐기 이력을 변조 불가능한 감사 로그로 관리합니다.',
    policy: '• 감사 로그는 INSERT 전용(수정/삭제 불가) 정책 적용\n• 관리자 권한 검증 필수',
    endpoint: 'POST /v1/security/evaluate',
    owner: '역할 B (NEXORA 기존 모듈 API화)'
  },
  infra: {
    badge: 'TIER 04 · INFRA',
    title: 'Shared Infrastructure & Isolation',
    subtitle: 'H2(PostgreSQL 모드) 테넌트 격리 · 인메모리 Rate Limit · 감사 로그',
    desc: '초기 운영 효율성과 확장성을 동시에 확보하기 위해 논리적 테넌트 격리(Row-Level Tenant ID) 기반의 공유 인프라를 사용합니다.',
    policy: '• 모든 Repository 쿼리에 tenant_id 조건 필수 바인딩\n• Rate Limit 카운터는 API Key 단위로 분리 (운영 전환 시 Redis Key vg:{tenantId}:{module}:*)',
    endpoint: '현재 H2 (MODE=PostgreSQL) · 운영 목표 PostgreSQL 16 + Redis 7',
    owner: '공통 합의 규칙 (전체 팀원 준수)'
  }
};

function selectArchNode(nodeKey) {
  document.querySelectorAll('.arch-node').forEach(el => el.classList.remove('selected'));
  const target = document.getElementById(`node-${nodeKey}`);
  if (target) target.classList.add('selected');

  const data = archData[nodeKey];
  if (!data) return;

  document.getElementById('inspector-badge').textContent = data.badge;
  document.getElementById('inspector-title').textContent = data.title;
  document.getElementById('inspector-subtitle').textContent = data.subtitle;
  document.getElementById('inspector-desc').textContent = data.desc;
  document.getElementById('inspector-policy').innerHTML = data.policy.replace(/\n/g, '<br/>');
  document.getElementById('inspector-endpoint').textContent = data.endpoint;
  document.getElementById('inspector-owner').textContent = data.owner;
}

function resetArchSimulation() {
  ['node-clients', 'node-gateway', 'gate-auth', 'gate-rate', 'gate-ssrf', 'gate-idem', 'node-mod-domain', 'node-mod-webhook', 'node-infra'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.classList.remove('flow-pass', 'flow-block');
  });
  const banner = document.getElementById('sim-status-banner');
  banner.classList.add('hidden');
}

function runFlowSimulation(flowType) {
  resetArchSimulation();
  const banner = document.getElementById('sim-status-banner');
  const statusText = document.getElementById('sim-status-text');
  const statusCode = document.getElementById('sim-status-code');
  banner.classList.remove('hidden');

  if (flowType === 'valid') {
    ['node-clients', 'node-gateway', 'gate-auth', 'gate-rate', 'gate-ssrf', 'gate-idem', 'node-mod-domain', 'node-infra'].forEach(id => {
      document.getElementById(id).classList.add('flow-pass');
    });
    banner.className = 'p-3.5 border border-emeraldOp bg-emerald-50 font-mono text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-emeraldOp';
    statusText.textContent = 'PASS: Client → API Key 인증 → Rate Limit 통과 → Domain 모듈 실행 → Tenant A DB & 감사 로그 저장 완료';
    statusCode.textContent = '200 OK (34ms)';
    selectArchNode('mod-domain');
  } else if (flowType === 'cross-tenant') {
    document.getElementById('node-clients').classList.add('flow-pass');
    document.getElementById('gate-auth').classList.add('flow-pass');
    document.getElementById('gate-idem').classList.add('flow-block');
    banner.className = 'p-3.5 border border-crimsonErr bg-rose-50 font-mono text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-crimsonErr';
    statusText.textContent = 'BLOCKED AT OWNERSHIP GUARD: Tenant A 키로 Tenant B 리소스 ID 조회 시도 감지 — 비즈니스 모듈 진입 전 즉시 차단됨';
    statusCode.textContent = '403 TENANT_ACCESS_DENIED';
    selectArchNode('gateway');
  } else if (flowType === 'ssrf') {
    document.getElementById('node-clients').classList.add('flow-pass');
    document.getElementById('gate-auth').classList.add('flow-pass');
    document.getElementById('gate-ssrf').classList.add('flow-block');
    banner.className = 'p-3.5 border border-crimsonErr bg-rose-50 font-mono text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-crimsonErr';
    statusText.textContent = 'BLOCKED AT SSRF GUARD: 사설/메타데이터 IP(169.254.169.254) 입력 감지 — 외부 소켓 연결 시도 전 차단됨';
    statusCode.textContent = '422 SSRF_TARGET_BLOCKED';
    selectArchNode('gateway');
  } else if (flowType === 'replay') {
    document.getElementById('node-clients').classList.add('flow-pass');
    document.getElementById('gate-auth').classList.add('flow-pass');
    document.getElementById('gate-idem').classList.add('flow-block');
    document.getElementById('node-mod-webhook').classList.add('flow-block');
    banner.className = 'p-3.5 border border-crimsonErr bg-rose-50 font-mono text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-2 text-crimsonErr';
    statusText.textContent = 'BLOCKED AT REPLAY GUARD: 300초 초과 Timestamp 또는 Redis에 이미 등록된 Nonce 재전송 감지 — 중복 처리 방지';
    statusCode.textContent = '401 REPLAY_DETECTED';
    selectArchNode('mod-webhook');
  }
}

window.addEventListener('DOMContentLoaded', () => {
  // nothing to pre-render: nodes are static markup
});
