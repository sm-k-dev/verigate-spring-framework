/* VERIGATE — 05 admin console page script (split from the single-file prototype) */
// -------------------------------------------------------------------------
// 9. PLATFORM ADMIN CONSOLE (TENANTS, ABUSE CONTROL, RULESETS, AUDIT)
// -------------------------------------------------------------------------
let platformTenants = [
  { id: 'ten_9f8a2c4e', org: 'acme-fintech-kr', plan: 'PRO', isolation: 'ROW_ID + CIDR', quota: '300,000/mo', status: 'ACTIVE' },
  { id: 'ten_4c11b80a', org: 'k-cloud-commerce', plan: 'ENTERPRISE', isolation: 'DEDICATED_SCHEMA', quota: '2,000,000/mo', status: 'ACTIVE' },
  { id: 'ten_77d2e91f', org: 'shinhan-insur-lab', plan: 'STARTER', isolation: 'ROW_ID', quota: '100,000/mo', status: 'ACTIVE' },
  { id: 'ten_109a4f22', org: 'suspicious-crawler-io', plan: 'FREE', isolation: 'ROW_ID', quota: '15,000/mo', status: 'SUSPENDED' }
];

let globalAdminKeys = [
  { prefix: 'vg_live_98a1...', tenant: 'acme-fintech-kr', rpm: '42 / 120', score: 'LOW (8)', state: 'ACTIVE' },
  { prefix: 'vg_live_71e9...', tenant: 'k-cloud-commerce', rpm: '310 / 600', score: 'LOW (12)', state: 'ACTIVE' },
  { prefix: 'vg_free_882b...', tenant: 'suspicious-crawler-io', rpm: '29 / 30', score: 'HIGH (89 · SSRF)', state: 'LOCKED' },
  { prefix: 'vg_old_1102...', tenant: 'acme-fintech-kr', rpm: '0 / 120', score: 'NONE', state: 'REVOKED' }
];

let platformRules = [
  { id: 'RULE-SSRF-01', name: 'Private IP & Cloud Metadata Block', desc: '10.0.0.0/8, 127.0.0.0/8, 169.254.169.254 및 localhost 차단', enabled: true },
  { id: 'RULE-HOOK-02', name: 'Webhook Replay Window (300s)', desc: 'HMAC 서명 검증 및 300초 초과 타임스탬프 / Redis Nonce 중복 차단', enabled: true },
  { id: 'RULE-SEC-03', name: 'High-Entropy Secret Masking', desc: 'AWS/GCP/JWT 토큰 탐지 시 응답 및 감사 로그 원문 자동 마스킹', enabled: true },
  { id: 'RULE-OPS-04', name: 'Auto-Quarantine Brute Force IP', desc: '1분 내 20회 이상 인증 실패 발생 시 출발지 IP 15분 자동 격리', enabled: false }
];

let adminAuditEntries = [
  { time: '2026-12-07 10:12:04', operator: '윤재호 (PLATFORM_OPS)', action: 'LOCK_ABUSE_KEY', target: 'vg_free_882b... (SSRF Probe)' },
  { time: '2026-12-07 09:45:19', operator: '서지훈 (ORG_ADMIN)', action: 'UPDATE_IP_ALLOWLIST', target: 'acme-fintech-kr (203.0.113.0/24)' },
  { time: '2026-12-06 18:20:51', operator: '윤재호 (PLATFORM_OPS)', action: 'ENABLE_RULESET', target: 'RULE-SSRF-01' }
];

function pushAdminAudit(action, target) {
  const now = new Date().toISOString().replace('T', ' ').substring(0, 19);
  adminAuditEntries.unshift({
    time: now,
    operator: `${sessionState.userName} (${sessionState.role})`,
    action,
    target
  });
  renderAdminAudit();
}

function switchAdminTab(tab) {
  ['tenants', 'abuse', 'rules', 'health'].forEach(t => {
    const panel = document.getElementById(`admin-${t}`);
    const btn = document.getElementById(`atab-${t}`);
    if (!panel || !btn) return;
    if (t === tab) {
      panel.classList.remove('hidden');
      btn.className = 'px-3 py-1.5 bg-ink text-white border border-borderDark font-bold cursor-pointer';
    } else {
      panel.classList.add('hidden');
      btn.className = 'px-3 py-1.5 bg-surface text-ink hover:bg-surfaceAlt border border-borderDark font-semibold cursor-pointer';
    }
  });
}

function renderAdminTenants() {
  const tbody = document.getElementById('admin-tenants-tbody');
  if (!tbody) return;
  const q = (document.getElementById('admin-tenant-search')?.value || '').toLowerCase();
  const filtered = platformTenants.filter(t => t.org.toLowerCase().includes(q) || t.id.toLowerCase().includes(q));
  tbody.innerHTML = filtered.map((t, idx) => `
    <tr>
      <td class="py-2.5 px-3"><div class="font-bold text-ink">${t.org}</div><div class="text-[11px] text-inkMuted">${t.id}</div></td>
      <td class="py-2.5 px-3 font-bold">${t.plan}</td>
      <td class="py-2.5 px-3 text-inkMuted">${t.isolation}</td>
      <td class="py-2.5 px-3">${t.quota}</td>
      <td class="py-2.5 px-3">${t.status === 'ACTIVE' ? '<span class="text-emeraldOp font-bold">● ACTIVE</span>' : '<span class="text-crimsonErr font-bold">■ SUSPENDED</span>'}</td>
      <td class="py-2.5 px-3 text-emeraldOp font-bold">
        <button onclick="toggleTenantStatus(${idx})" class="px-2.5 py-1 border border-borderLight bg-surfaceAlt hover:bg-white text-[11px] font-bold cursor-pointer">
          ${t.status === 'ACTIVE' ? '정지 (Suspend)' : '활성화 (Activate)'}
        </button>
      </td>
    </tr>
  `).join('');
}

function toggleTenantStatus(idx) {
  const t = platformTenants[idx];
  if (!t) return;
  t.status = t.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
  renderAdminTenants();
  pushAdminAudit('TOGGLE_TENANT_STATUS', `${t.org} -> ${t.status}`);
  showToast(`테넌트 [${t.org}] 상태가 ${t.status}로 변경되었습니다.`);
}

function renderAdminGlobalKeys() {
  const tbody = document.getElementById('admin-keys-tbody');
  if (!tbody) return;
  const filter = document.getElementById('admin-key-filter')?.value || 'ALL';
  const rows = globalAdminKeys.filter(k => filter === 'ALL' || k.state === filter);
  tbody.innerHTML = rows.map((k, idx) => `
    <tr>
      <td class="py-2.5 px-3 font-bold">${k.prefix}</td>
      <td class="py-2.5 px-3">${k.tenant}</td>
      <td class="py-2.5 px-3">${k.rpm}</td>
      <td class="py-2.5 px-3 ${k.score.includes('HIGH') ? 'text-crimsonErr font-bold' : 'text-inkMuted'}">${k.score}</td>
      <td class="py-2.5 px-3 font-bold ${k.state === 'ACTIVE' ? 'text-emeraldOp' : 'text-crimsonErr'}">${k.state}</td>
      <td class="py-2.5 px-3 text-emeraldOp font-bold">
        ${k.state === 'REVOKED' ? '<span class="text-inkMuted text-[11px]">폐기됨</span>' : `
          <button onclick="toggleGlobalKeyLock(${idx})" class="px-2.5 py-1 border border-borderLight bg-surfaceAlt hover:bg-white text-[11px] font-bold cursor-pointer">
            ${k.state === 'LOCKED' ? '잠금 해제' : '즉시 잠금 (Lock)'}
          </button>
        `}
      </td>
    </tr>
  `).join('');
}

function toggleGlobalKeyLock(idx) {
  const k = globalAdminKeys[idx];
  if (!k) return;
  k.state = k.state === 'LOCKED' ? 'ACTIVE' : 'LOCKED';
  renderAdminGlobalKeys();
  pushAdminAudit('TOGGLE_KEY_LOCK', `${k.prefix} -> ${k.state}`);
  showToast(`키 [${k.prefix}] 상태가 ${k.state}로 전환되었습니다.`);
}

function renderAdminRules() {
  const grid = document.getElementById('admin-rules-grid');
  if (!grid) return;
  grid.innerHTML = platformRules.map((r, idx) => `
    <div class="p-4 bg-surfaceAlt border border-borderLight flex items-start justify-between gap-3">
      <div>
        <div class="font-bold text-signal text-[11px]">${r.id}</div>
        <div class="font-bold text-ink text-sm mt-0.5">${r.name}</div>
        <p class="font-sans text-xs text-inkMuted mt-1">${r.desc}</p>
      </div>
      <button onclick="togglePlatformRule(${idx})" class="px-2.5 py-1 border border-borderDark font-bold text-[11px] shrink-0 cursor-pointer ${r.enabled ? 'bg-emeraldOp text-white' : 'bg-surface text-inkMuted border-borderLight'}">
        ${r.enabled ? 'ENABLED' : 'DISABLED'}
      </button>
    </div>
  `).join('');
}

function togglePlatformRule(idx) {
  const r = platformRules[idx];
  if (!r) return;
  r.enabled = !r.enabled;
  renderAdminRules();
  pushAdminAudit('TOGGLE_SECURITY_RULE', `${r.id} -> ${r.enabled ? 'ENABLED' : 'DISABLED'}`);
  showToast(`정책 룰 [${r.id}]가 ${r.enabled ? '활성화' : '비활성화'}되었습니다.`);
}

function runRuleDryTest() {
  const input = (document.getElementById('rule-test-input')?.value || '').trim();
  const box = document.getElementById('rule-test-result');
  if (!input) return;
  const lower = input.toLowerCase();
  if (lower.includes('169.254.') || lower.includes('127.0.0.1') || lower.includes('localhost') || lower.includes('10.0.')) {
    box.className = 'p-2.5 bg-ink text-rose-400 font-bold';
    box.textContent = `[BLOCKED · RULE-SSRF-01] 내부망/메타데이터 타겟 감지됨: "${input}" → HTTP 422 SSRF_TARGET_BLOCKED`;
  } else if (lower.includes('akia') || lower.includes('wjalr') || lower.includes('sk_live_')) {
    box.className = 'p-2.5 bg-ink text-rose-400 font-bold';
    box.textContent = `[DETECTED · RULE-SEC-03] 민감 자격증명 패턴 탐지됨 → 마스킹 처리 및 CRITICAL 경고 반환`;
  } else {
    box.className = 'p-2.5 bg-ink text-emerald-300';
    box.textContent = `[PASS] 모든 활성 보안 룰 통과: "${input}"`;
  }
}

function renderAdminAudit() {
  const tbody = document.getElementById('admin-audit-tbody');
  if (!tbody) return;
  tbody.innerHTML = adminAuditEntries.map(e => `
    <tr>
      <td class="py-2 px-3 text-inkMuted">${e.time}</td>
      <td class="py-2 px-3 font-bold text-ink">${e.operator}</td>
      <td class="py-2 px-3 text-signal font-bold">${e.action}</td>
      <td class="py-2 px-3">${e.target}</td>
    </tr>
  `).join('');
}

window.addEventListener('DOMContentLoaded', () => {
  renderAdminTenants();
  renderAdminGlobalKeys();
  renderAdminRules();
  renderAdminAudit();
});
