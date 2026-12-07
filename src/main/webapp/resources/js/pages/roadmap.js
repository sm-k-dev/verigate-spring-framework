/* VERIGATE — 07 roadmap & decisions page script (split from the single-file prototype) */
let teamDecisions = [
  { id: 'DEC-001', topic: '프로젝트 정식 제품명 및 도메인 확정 (VERIGATE)', owner: '전체 합의', status: '합의 완료' },
  { id: 'DEC-002', topic: 'Spring Framework 6.2 Modular Monolith 단일 저장소 및 패키지 경계 규칙', owner: '역할 A / B', status: '합의 완료' },
  { id: 'DEC-003', topic: 'API Key 해시 저장(SHA-256) 및 테넌트 Row-Level 격리 전략', owner: '역할 A', status: '합의 완료' },
  { id: 'DEC-004', topic: '외부 URL/도메인 검사 모듈 공통 SSRF 차단 정책 및 타임아웃 기준', owner: '역할 C / D', status: '합의 완료' },
  { id: 'DEC-005', topic: 'PostgreSQL / Redis 운영 호스팅 및 스테이징 배포 환경 확정', owner: '역할 A / B', status: '협의 중' },
  { id: 'DEC-006', topic: '베타 티어별 Rate Limit 수치 및 초과 시 429 표준 응답 헤더 규격', owner: '역할 A', status: '협의 중' },
  { id: 'DEC-007', topic: '외부 공개 베타 런칭 기준(성능·보안 테스트 통과 임계치)', owner: '전체 합의', status: '미논의' }
];

function renderDecisions() {
  const container = document.getElementById('decisions-list');
  container.innerHTML = teamDecisions.map((d, idx) => {
    const badgeStyle = d.status === '합의 완료'
      ? 'bg-emeraldOp/15 text-emeraldOp border-emeraldOp'
      : d.status === '협의 중'
        ? 'bg-amberWarn/15 text-amberWarn border-amberWarn'
        : 'bg-surfaceAlt text-inkMuted border-borderLight';
    return `
      <div class="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <div>
          <div class="flex items-center gap-2">
            <span class="font-bold text-signal">${d.id}</span>
            <span class="text-inkMuted text-[11px]">· ${d.owner}</span>
          </div>
          <div class="font-sans text-sm font-medium text-ink mt-0.5">${d.topic}</div>
        </div>
        <button onclick="cycleDecisionStatus(${idx})" class="px-2.5 py-1 border font-bold text-[11px] shrink-0 self-start sm:self-center cursor-pointer ${badgeStyle}">
          ${d.status} ↻
        </button>
      </div>
    `;
  }).join('');
}

function cycleDecisionStatus(idx) {
  const states = ['미논의', '협의 중', '합의 완료'];
  const cur = teamDecisions[idx].status;
  teamDecisions[idx].status = states[(states.indexOf(cur) + 1) % states.length];
  renderDecisions();
  showToast(`${teamDecisions[idx].id} 상태 변경: ${teamDecisions[idx].status}`);
}


const roadmapPhases = [
  {
    phase: 'PHASE 01 · 1~3주',
    title: '공통 플랫폼 & 보안 기반',
    goal: 'DB 스키마, API Key 인증, 테넌트 격리, SSRF 가드, 공통 예외/감사 로그 확정',
    items: [
      { owner: 'A', text: 'Spring Security 필터 체인, API Key 발급/해시 검증, Rate Limit 연동' },
      { owner: 'B', text: 'PostgreSQL Tenant Row-ID 모델링, NEXORA 핵심 도메인 경계 정리' },
      { owner: 'C', text: '공통 SSRF 차단 유틸리티 및 HTTP 클라이언트 타임아웃 정책 수립' },
      { owner: 'D', text: 'Webhook Nonce/타임스탬프 검증 스토어 및 공통 예외 규약 초안' }
    ]
  },
  {
    phase: 'PHASE 02 · 4~8주',
    title: '핵심 MVP 4개 모듈 구축',
    goal: 'Domain, Reliability, Secret, Webhook API 엔드포인트 구현 및 통합 테스트',
    items: [
      { owner: 'A', text: '개발자 포털 01~03 화면(대시보드, 리포트, API Key 관리) 구현' },
      { owner: 'B', text: 'SentinelOps / Security 정책 평가 모듈 기반 이식 및 격리 테스트' },
      { owner: 'C', text: 'Domain TLS/DNS 진단 및 API Reliability 프로빙 API 구현' },
      { owner: 'D', text: 'Secret Detector 패턴/엔트로피 스캔 및 Webhook 서명 검증 API 구현' }
    ]
  },
  {
    phase: 'PHASE 03 · 9~12주',
    title: 'NEXORA 모듈 통합 & 포털 완성',
    goal: '전체 6개 모듈 연동, OpenAPI 문서/샌드박스, 회원/결제 및 관리자 콘솔 통합',
    items: [
      { owner: 'A', text: '회원/RBAC/청구 플로우 및 테넌트 격리 설정 화면 연동' },
      { owner: 'B', text: 'SentinelOps 외부 이벤트 수집 API 및 보안 이벤트 인시던트 연동' },
      { owner: 'C', text: '비동기/스케줄 기반 모니터링 이력 조회 및 성능 튜닝' },
      { owner: 'D', text: '플랫폼 관리자 룰셋 제어 및 CI/CD 자동화 파이프라인 구축' }
    ]
  },
  {
    phase: 'PHASE 04 · 13~16주',
    title: '보안 검증 · 베타 릴리스',
    goal: '교차 테넌트/SSRF/재전송 공격 시나리오 검증, 부하 테스트 및 외부 베타 공개',
    items: [
      { owner: 'A', text: '베타 온보딩 검증, 쿼터/로그 모니터링 및 피드백 수집' },
      { owner: 'B', text: '테넌트 교차 접근 차단 회귀 테스트 및 감사 로그 무결성 점검' },
      { owner: 'C', text: '외부 대상 타임아웃/장애 복구 테스트 및 지연시간 최적화' },
      { owner: 'D', text: '웹훅 Replay 방어 및 시크릿 스캔 오탐/미탐 튜닝' }
    ]
  }
];

function filterRoadmap(role) {
  ['ALL', 'A', 'B', 'C', 'D'].forEach(r => {
    const btn = document.getElementById(`rm-filter-${r}`);
    if (!btn) return;
    if (r === role) {
      btn.className = 'rm-filter-btn px-3 py-1.5 bg-ink text-white border border-borderDark font-bold cursor-pointer';
    } else {
      btn.className = 'rm-filter-btn px-3 py-1.5 bg-surfaceAlt text-ink border border-borderLight cursor-pointer';
    }
  });

  const grid = document.getElementById('roadmap-phases-grid');
  grid.innerHTML = roadmapPhases.map(p => {
    const visibleItems = role === 'ALL' ? p.items : p.items.filter(it => it.owner === role);
    return `
      <div class="bg-surface border border-borderDark p-4 flex flex-col justify-between space-y-3">
        <div>
          <div class="font-mono text-[11px] font-bold text-signal">${p.phase}</div>
          <h3 class="font-display text-lg font-bold text-ink mt-0.5">${p.title}</h3>
          <p class="text-xs text-inkMuted mt-1 leading-relaxed border-b border-borderLight pb-2.5">${p.goal}</p>
          <ul class="space-y-2 mt-3 font-mono text-xs">
            ${visibleItems.map(it => `
              <li class="p-2 bg-surfaceAlt border border-borderLight">
                <span class="px-1.5 py-0.5 bg-ink text-white text-[10px] font-bold mr-1">역할 ${it.owner}</span>
                <span class="text-ink leading-relaxed">${it.text}</span>
              </li>
            `).join('')}
          </ul>
        </div>
      </div>
    `;
  }).join('');
}

window.addEventListener('DOMContentLoaded', () => {
  filterRoadmap('ALL');
  renderDecisions();
});
