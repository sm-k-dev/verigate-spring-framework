/*
 * VERIGATE — common.js
 * Loaded on every page. Holds the helpers every page shares:
 *   - VG namespace: context path, CSRF token, session (rendered by the server), flash values
 *   - toast / clipboard helpers
 *   - page navigation (switchMainView → real URLs instead of the prototype's hidden tabs)
 *   - session strip sync, sign-out
 *   - legal / DPA / security whitepaper modal (footer)
 */

// ---------------------------------------------------------------------------
// 0. SERVER-PROVIDED CONTEXT (data-* attributes on <body>, <meta> CSRF tags)
// ---------------------------------------------------------------------------
const VG = (() => {
  const d = document.body.dataset;
  const meta = name => document.querySelector(`meta[name="${name}"]`)?.content || '';
  const ctx = d.ctx || '';

  const routes = {
    brand: '/', arch: '/architecture', portal: '/portal', member: '/member',
    admin: '/admin', auth: '/auth/login', roadmap: '/roadmap', status: '/status'
  };

  /** fetch wrapper for the portal's session-authenticated JSON endpoints (adds CSRF header). */
  async function api(method, path, body) {
    const headers = { 'Accept': 'application/json' };
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    const csrfHeader = meta('_csrf_header');
    if (csrfHeader && method !== 'GET') headers[csrfHeader] = meta('_csrf');
    const res = await fetch(ctx + path, {
      method, headers, credentials: 'same-origin',
      body: body === undefined ? undefined : JSON.stringify(body)
    });
    if (res.status === 401 || res.redirected) {
      location.href = ctx + routes.auth;
      throw new Error('UNAUTHENTICATED');
    }
    const data = res.status === 204 ? null : await res.json().catch(() => null);
    if (!res.ok) {
      const msg = (data && (data.detail || data.message)) || `HTTP ${res.status}`;
      throw new Error(msg);
    }
    return data;
  }

  return {
    ctx,
    routes,
    url: path => ctx + path,
    api,
    demo: { password: d.demoPassword || '' },
    flash: { toast: d.flashToast || '', newKey: d.flashKey || '' },
    session: {
      signedIn: d.signedIn === 'true',
      userName: d.userName || '',
      email: d.email || '',
      title: d.title || '',
      orgName: d.orgName || '',
      tenantId: d.tenantId || '',
      role: d.role || 'GUEST',
      plan: d.plan || 'FREE'
    }
  };
})();

// ---------------------------------------------------------------------------
// 1. TOAST & CLIPBOARD HELPERS (No alert/confirm)
// ---------------------------------------------------------------------------
function showToast(message, type = 'info') {
  const container = document.getElementById('toast-container');
  const toast = document.createElement('div');
  const bg = type === 'error' ? 'bg-crimsonErr text-white' : 'bg-ink text-white';
  toast.className = `pointer-events-auto px-4 py-2.5 ${bg} shadow-editorial font-mono text-xs font-medium transition-opacity duration-300`;
  toast.textContent = message;
  container.appendChild(toast);

  setTimeout(() => {
    toast.style.opacity = '0';
    setTimeout(() => toast.remove(), 300);
  }, 2800);
}

function copyText(text, label = '텍스트') {
  const tempInput = document.createElement('textarea');
  tempInput.value = text;
  document.body.appendChild(tempInput);
  tempInput.select();
  document.execCommand('copy');
  document.body.removeChild(tempInput);
  showToast(`${label} 복사 완료`);
}

/** Escape text before putting it into innerHTML templates. */
function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[ch]));
}

// ---------------------------------------------------------------------------
// 2. NAVIGATION — every former "view" is now its own URL / controller
// ---------------------------------------------------------------------------
function switchMainView(viewName, params) {
  const path = VG.routes[viewName] || '/';
  const qs = params ? '?' + new URLSearchParams(params).toString() : '';
  location.href = VG.url(path) + qs;
}

function openPortalSubView(subTab, presetModule = null) {
  const params = { tab: subTab };
  if (presetModule) params.module = presetModule;
  switchMainView('portal', params);
}

// ---------------------------------------------------------------------------
// 3. SESSION STATE (rendered by Spring Security → body data-* → here)
// ---------------------------------------------------------------------------
let sessionState = { ...VG.session };

function syncSessionUI() {
  const set = (id, text) => { const el = document.getElementById(id); if (el) el.textContent = text; };
  if (sessionState.signedIn) {
    set('session-user-name', sessionState.userName);
    set('session-user-email', ` (${sessionState.email})`);
    set('session-org-label', sessionState.orgName);
    set('session-tenant-label', sessionState.tenantId);
    set('session-role-badge', sessionState.role);
    set('session-plan-badge', `${sessionState.plan} PLAN`);
  }
  // page-level labels (present only on some pages)
  set('portal-org-name', sessionState.orgName);
  set('portal-tenant-id', sessionState.tenantId);
  set('member-profile-role', sessionState.role);
  set('admin-role-indicator', `ACTIVE OPERATOR: ${sessionState.userName} (${sessionState.role})`);
  const setVal = (id, v) => { const el = document.getElementById(id); if (el && v) el.value = v; };
  setVal('profile-name-input', sessionState.userName);
  setVal('profile-email-input', sessionState.email);
  setVal('profile-title-input', sessionState.title);
}

function signOutSession() {
  const form = document.getElementById('logout-form');
  if (form) form.submit();
  else switchMainView('auth');
}

/** Audit hook used by several pages. The admin page overrides it to render its audit table;
 *  real audit records are written server-side (see AuditService). */
function pushAdminAudit(action, target) {
  console.debug('[audit]', action, target);
}

// ---------------------------------------------------------------------------
// 4. LEGAL / COMPLIANCE MODAL (footer links, sign-up consent)
// ---------------------------------------------------------------------------
const legalDocs = {
  terms: {
    title: 'VERIGATE 서비스 이용약관 (Terms of Service)',
    body: `
      <p><strong>제1조 (목적)</strong> 본 약관은 VERIGATE 보안·안정성 API 플랫폼(이하 "서비스")의 이용 조건 및 테넌트 권리·의무를 규정합니다.</p>
      <p><strong>제2조 (적법한 스캔 범위 준수)</strong> 고객사는 Domain Security 및 API Reliability 모듈을 자사가 소유하거나 명시적 보안 점검 승인을 받은 도메인 및 엔드포인트에 한해 호출해야 합니다.</p>
      <p><strong>제3조 (쿼터 및 공정 사용)</strong> 요금제별 분당/월간 호출 한도(Rate Limit)를 초과하는 비정상 버스트 트래픽은 429 응답 코드로 제한될 수 있습니다.</p>
    `
  },
  privacy: {
    title: '테넌트 데이터 처리방침 및 DPA (Data Processing Addendum)',
    body: `
      <p><strong>1. 논리적 테넌트 격리:</strong> 모든 고객 데이터는 고유 <code>tenant_id</code> 기준으로 논리적 파티셔닝되며 타 테넌트와의 교차 조회가 원천 차단됩니다.</p>
      <p><strong>2. 민감정보 비저장 원칙:</strong> Secret Detector API로 전송된 원본 페이로드는 메모리 스캔 직후 즉시 파기되며 마스킹된 탐지 메타데이터만 감사 로그에 남습니다.</p>
      <p><strong>3. 암호화 기준:</strong> 전송 구간 TLS 1.3 및 저장 구간 AES-256-GCM 암호화를 적용하며 API Key는 SHA-256 해시로만 보관합니다.</p>
    `
  },
  security: {
    title: 'VERIGATE 보안 아키텍처 백서 & SSRF 방어 규약',
    body: `
      <p><strong>1. 다계층 SSRF 차단:</strong> 외부 URL/도메인 검사 전 DNS 해석 결과를 검증하여 루프백(127.0.0.0/8), 사설망(10/8, 172.16/12, 192.168/16), 클라우드 메타데이터(169.254.169.254) 접근을 422 코드로 즉시 차단합니다.</p>
      <p><strong>2. Replay Attack 방어:</strong> Webhook 검증 시 HMAC-SHA256 상수 시간 비교와 함께 300초 타임스탬프 윈도우 및 Redis Nonce 중복 검사를 수행합니다.</p>
      <p><strong>3. 불변 감사 추적:</strong> 모든 API 키 발급/폐기, 권한 변경, 정책 수정 이력은 Append-only 감사 로그로 보존됩니다.</p>
    `
  }
};

function openLegalModal(type) {
  const doc = legalDocs[type] || legalDocs.terms;
  document.getElementById('legal-modal-title').textContent = doc.title;
  document.getElementById('legal-modal-body').innerHTML = doc.body;
  document.getElementById('legal-modal').classList.remove('hidden');
}

function closeLegalModal() {
  document.getElementById('legal-modal').classList.add('hidden');
}

// Main nav is a horizontal scroll strip below lg: — bring the current tab into view and
// fade the edge(s) where more tabs are hidden (.nav-more-left / .nav-more-right in verigate.css).
function initMainNavScroll() {
  const nav = document.querySelector('nav[aria-label="Main Views"]');
  if (!nav) return;
  const active = nav.querySelector('.tab-active');
  if (active && nav.scrollWidth > nav.clientWidth) {
    nav.scrollLeft = active.offsetLeft - (nav.clientWidth - active.offsetWidth) / 2;
  }
  const update = () => {
    nav.classList.toggle('nav-more-left', nav.scrollLeft > 2);
    nav.classList.toggle('nav-more-right', nav.scrollLeft + nav.clientWidth < nav.scrollWidth - 2);
  };
  update();
  nav.addEventListener('scroll', update, { passive: true });
  window.addEventListener('resize', update);
}

window.addEventListener('DOMContentLoaded', () => {
  syncSessionUI();
  initMainNavScroll();
  if (VG.flash.toast) showToast(VG.flash.toast);
});
