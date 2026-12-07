/* VERIGATE — 04 member & billing page script (split from the single-file prototype) */
// -------------------------------------------------------------------------
// 8. MEMBER PORTAL (PROFILE, 2FA, SESSIONS, TEAM RBAC, BILLING)
// -------------------------------------------------------------------------
let twoFactorEnabled = true;
let activeSessions = [
  { id: 'ses_1', device: 'macOS · Chrome 131 (Current)', ip: '203.0.113.45 · Busan, KR', lastActive: '방금 전', current: true },
  { id: 'ses_2', device: 'Ubuntu Linux · CI Runner CLI', ip: '198.51.100.14 · Seoul, KR', lastActive: '38분 전', current: false },
  { id: 'ses_3', device: 'iOS · Safari Mobile', ip: '203.0.113.88 · Seoul, KR', lastActive: '2일 전', current: false }
];

// Team roles = the account.role values the server uses (PLATFORM_OPS is VERIGATE staff, never a team member)
const TEAM_ROLES = { ORG_ADMIN: '조직 관리자', DEVELOPER: '개발자' };
const roleLabel = role => `${TEAM_ROLES[role] || role} (${role})`;

let teamMembers = [
  { id: 'm1', name: '서지훈', email: 'jihoon.seo@acme-fintech.kr', status: 'ACTIVE', role: 'ORG_ADMIN', tfa: true, self: true },
  { id: 'm2', name: '김민수', email: 'minsu.kim@acme-fintech.kr', status: 'ACTIVE', role: 'DEVELOPER', tfa: true },
  { id: 'm3', name: '이서연', email: 'seoyeon.lee@acme-fintech.kr', status: 'INVITED', role: 'ORG_ADMIN', tfa: false }
];

const billingPlans = [
  { id: 'FREE', name: 'FREE', price: '$0/mo', quota: '15,000 calls/mo', features: 'MVP 4모듈 · 30 RPM · 7일 로그' },
  { id: 'STARTER', name: 'STARTER', price: '$49/mo', quota: '100,000 calls/mo', features: 'MVP 4모듈 + Sentinel · 60 RPM · 30일 로그' },
  { id: 'PRO', name: 'PRO', price: '$149/mo', quota: '300,000 calls/mo', features: '전체 6모듈 · 120 RPM · 90일 로그 · RBAC' },
  { id: 'ENTERPRISE', name: 'ENTERPRISE', price: '$490/mo', quota: '2,000,000 calls/mo', features: '전용 한도 · 600 RPM · 365일 감사 · SLA' }
];

let billingInvoices = [
  { id: 'INV-2026-12', date: '2026-12-01', plan: 'PRO', amount: '$149.00', status: 'PAID' },
  { id: 'INV-2026-11', date: '2026-11-01', plan: 'PRO', amount: '$149.00', status: 'PAID' },
  { id: 'INV-2026-10', date: '2026-10-01', plan: 'STARTER', amount: '$49.00', status: 'PAID' }
];

function switchMemberTab(tab) {
  ['profile', 'team', 'keys', 'billing'].forEach(t => {
    const panel = document.getElementById(`member-${t}`);
    const btn = document.getElementById(`mtab-${t}`);
    if (t === tab) {
      panel.classList.remove('hidden');
      btn.className = 'px-3 py-1.5 bg-ink text-white border border-borderDark font-bold cursor-pointer';
    } else {
      panel.classList.add('hidden');
      btn.className = 'px-3 py-1.5 bg-surface text-ink hover:bg-surfaceAlt border border-borderDark font-semibold cursor-pointer';
    }
  });
}

function saveMemberProfile() {
  sessionState.userName = document.getElementById('profile-name-input').value.trim() || sessionState.userName;
  sessionState.email = document.getElementById('profile-email-input').value.trim() || sessionState.email;
  sessionState.title = document.getElementById('profile-title-input').value.trim() || sessionState.title;
  syncSessionUI();
  pushAdminAudit('UPDATE_PROFILE', sessionState.email);
  showToast('회원 프로필 및 알림 설정이 저장되었습니다.');
}

function toggleTwoFactor() {
  twoFactorEnabled = !twoFactorEnabled;
  const badge = document.getElementById('tfa-status-badge');
  const btn = document.getElementById('tfa-toggle-btn');
  if (twoFactorEnabled) {
    badge.textContent = '2FA ENABLED';
    badge.className = 'px-2 py-0.5 bg-emeraldOp text-white text-[10px]';
    btn.textContent = '활성화됨 (끄기)';
    btn.className = 'px-3 py-1.5 bg-emeraldOp text-white border border-borderLight font-bold cursor-pointer shrink-0';
    showToast('2단계 인증(TOTP)이 활성화되었습니다.');
  } else {
    badge.textContent = '2FA DISABLED';
    badge.className = 'px-2 py-0.5 bg-crimsonErr text-white text-[10px]';
    btn.textContent = '비활성화됨 (켜기)';
    btn.className = 'px-3 py-1.5 bg-surface text-ink border border-borderDark font-bold cursor-pointer shrink-0';
    showToast('2단계 인증(TOTP)이 비활성화되었습니다.', 'error');
  }
}

function changeMemberPassword() {
  const n1 = document.getElementById('pw-new-input').value;
  const n2 = document.getElementById('pw-confirm-input').value;
  if (!n1 || n1.length < 8) {
    showToast('새 비밀번호는 8자 이상 입력해 주세요.', 'error');
    return;
  }
  if (n1 !== n2) {
    showToast('새 비밀번호와 확인 입력이 일치하지 않습니다.', 'error');
    return;
  }
  document.getElementById('pw-current-input').value = '';
  document.getElementById('pw-new-input').value = '';
  document.getElementById('pw-confirm-input').value = '';
  pushAdminAudit('CHANGE_PASSWORD', sessionState.email);
  showToast('비밀번호가 성공적으로 변경되었습니다.');
}

function renderActiveSessions() {
  const tbody = document.getElementById('active-sessions-tbody');
  if (!tbody) return;
  tbody.innerHTML = activeSessions.map(s => `
    <tr>
      <td class="py-2.5 px-3 font-bold">${s.device}</td>
      <td class="py-2.5 px-3 text-inkMuted">${s.ip}</td>
      <td class="py-2.5 px-3">${s.lastActive}</td>
      <td class="py-2.5 px-3 text-emeraldOp font-bold">
        ${s.current ? '<span class="px-2 py-0.5 bg-emeraldOp/15 text-emeraldOp border border-emeraldOp text-[10px] font-bold">CURRENT</span>' : `<button onclick="revokeSession('${s.id}')" class="px-2 py-1 border border-crimsonErr text-crimsonErr hover:bg-crimsonErr hover:text-white text-[10px] font-bold cursor-pointer">세션 종료</button>`}
      </td>
    </tr>
  `).join('');
}

function revokeSession(id) {
  activeSessions = activeSessions.filter(s => s.id !== id);
  renderActiveSessions();
  showToast('선택한 활성 세션이 종료되었습니다.');
}

function renderTeamMembers() {
  const tbody = document.getElementById('team-members-tbody');
  if (!tbody) return;
  tbody.innerHTML = teamMembers.map(m => `
    <tr>
      <td class="py-3 px-3 text-right">
        <div class="py-2.5 px-3 font-bold text-emeraldOp">${m.name}</div>
        <div class="text-[11px] text-inkMuted">${m.email}</div>
      </td>
      <td class="py-3 px-3 text-right">
        <span class="px-2 py-0.5 text-[10px] font-bold border ${m.status === 'ACTIVE' ? 'bg-emeraldOp/15 text-emeraldOp border-emeraldOp' : 'bg-amberWarn/15 text-amberWarn border-amberWarn'}">${m.status}</span>
      </td>
      <td class="py-3 px-3 text-right">
        <select onchange="changeMemberRole('${m.id}', this.value)" class="px-2 py-1 bg-surfaceAlt border border-borderLight font-bold text-xs">
          ${Object.entries(TEAM_ROLES).map(([v, label]) => `<option value="${v}" ${m.role === v ? 'selected' : ''}>${label}</option>`).join('')}
        </select>
      </td>
      <td class="py-3 px-3">${m.tfa ? '<span class="text-emeraldOp font-bold">ON</span>' : '<span class="text-inkMuted">PENDING</span>'}</td>
      <td class="py-3 px-3 text-right">
        ${m.self ? '<span class="text-[11px] text-inkMuted">본인</span>' : `<button onclick="removeTeamMember('${m.id}')" class="px-2 py-1 border border-crimsonErr text-crimsonErr hover:bg-crimsonErr hover:text-white text-[10px] font-bold cursor-pointer">제거/취소</button>`}
      </td>
    </tr>
  `).join('');
}

function sendTeamInvite() {
  const emailInput = document.getElementById('invite-email-input');
  const role = document.getElementById('invite-role-select').value;
  const email = emailInput.value.trim();
  if (!email) {
    showToast('초대할 팀원의 이메일을 입력해 주세요.', 'error');
    return;
  }
  teamMembers.push({
    id: 'm_' + Date.now(),
    name: email.split('@')[0],
    email: email,
    status: 'INVITED',
    role: role,
    tfa: false
  });
  emailInput.value = '';
  renderTeamMembers();
  pushAdminAudit('INVITE_MEMBER', `${email} (${role})`);
  showToast(`${email} 님께 [${roleLabel(role)}] 역할 초대를 발송했습니다.`);
}

function changeMemberRole(id, newRole) {
  const m = teamMembers.find(item => item.id === id);
  if (!m) return;
  m.role = newRole;
  pushAdminAudit('CHANGE_RBAC_ROLE', `${m.email} -> ${newRole}`);
  showToast(`${m.email}의 역할이 [${roleLabel(newRole)}]로 변경되었습니다.`);
}

function removeTeamMember(id) {
  const target = teamMembers.find(item => item.id === id);
  teamMembers = teamMembers.filter(item => item.id !== id);
  renderTeamMembers();
  if (target) showToast(`${target.email} 멤버가 조직에서 제거되었습니다.`);
}

function renderBillingPlans() {
  const grid = document.getElementById('billing-plans-grid');
  if (!grid) return;
  grid.innerHTML = billingPlans.map(p => {
    const isCurrent = sessionState.plan === p.id;
    return `
      <div class="border ${isCurrent ? 'border-signal bg-[#FFFBF9]' : 'border-borderLight bg-surfaceAlt'} p-4 flex flex-col justify-between space-y-4 font-mono text-xs">
        <div>
          <div class="flex items-center justify-between">
            <span class="font-display font-bold text-base text-ink">${p.name}</span>
            ${isCurrent ? '<span class="px-1.5 py-0.5 bg-signal text-white text-[10px] font-bold">ACTIVE</span>' : ''}
          </div>
          <div class="font-display text-2xl font-bold text-ink mt-2">${p.price}</div>
          <div class="font-bold text-emeraldOp mt-1">${p.quota}</div>
          <p class="text-[11px] text-inkMuted mt-2 leading-relaxed">${p.features}</p>
        </div>
        <button onclick="selectBillingPlan('${p.id}')" class="w-full py-2 border border-borderDark font-bold cursor-pointer ${isCurrent ? 'bg-ink text-white' : 'bg-surface hover:bg-ink hover:text-white'}">
          ${isCurrent ? '현재 이용 중' : '플랜 전환하기'}
        </button>
      </div>
    `;
  }).join('');
}

function applyPlanUsage(planId) {
  const limits = { FREE: 15000, STARTER: 100000, PRO: 300000, ENTERPRISE: 2000000 };
  const prices = { FREE: '$0.00', STARTER: '$49.00', PRO: '$149.00', ENTERPRISE: '$490.00' };
  const used = 48910;
  const max = limits[planId] || 300000;
  const pct = Math.min(100, ((used / max) * 100)).toFixed(1);

  document.getElementById('billing-current-plan-tag').textContent = `CURRENT: ${planId} (${prices[planId]}/mo)`;
  document.getElementById('billing-quota-text').textContent = `${used.toLocaleString()} / ${max.toLocaleString()} calls (${pct}%)`;
  document.getElementById('billing-quota-bar').style.width = `${pct}%`;
  document.getElementById('billing-est-amount').textContent = `${prices[planId]} USD`;
  const tierLabel = document.getElementById('portal-tier-label');
  if (tierLabel) tierLabel.textContent = `TIER: ${planId} (${max.toLocaleString()} req/mo)`;
}

function selectBillingPlan(planId) {
  sessionState.plan = planId;
  syncSessionUI();
  renderBillingPlans();
  applyPlanUsage(planId);
  const priceMap = { FREE: '$0.00', STARTER: '$49.00', PRO: '$149.00', ENTERPRISE: '$490.00' };
  billingInvoices.unshift({
    id: `INV-2026-${Math.floor(Math.random() * 89 + 13)}`,
    date: '2026-12-07',
    plan: planId,
    amount: priceMap[planId],
    status: 'PAID'
  });
  renderInvoices();
  pushAdminAudit('CHANGE_PLAN', `${sessionState.orgName} -> ${planId}`);
  showToast(`요금제가 [${planId}] 플랜으로 전환되었습니다.`);
}

function renderInvoices() {
  const tbody = document.getElementById('invoices-tbody');
  if (!tbody) return;
  tbody.innerHTML = billingInvoices.map(inv => `
    <tr>
      <td class="py-2.5 px-3 font-bold">${inv.id}</td>
      <td class="py-2.5 px-3 text-inkMuted">${inv.date}</td>
      <td class="py-2.5 px-3">${inv.plan}</td>
      <td class="py-2.5 px-3 font-bold">${inv.amount}</td>
      <td class="py-2.5 px-3"><span class="text-emeraldOp font-bold">● ${inv.status}</span></td>
      <td class="py-2.5 px-3 text-emeraldOp font-bold">
        <button onclick="viewInvoiceDetail('${inv.id}')" class="px-2 py-1 border border-borderLight bg-surfaceAlt hover:bg-white text-[10px] font-bold cursor-pointer">영수증 보기</button>
      </td>
    </tr>
  `).join('');
}

function viewInvoiceDetail(id) {
  const inv = billingInvoices.find(i => i.id === id);
  if (!inv) return;
  showToast(`[${inv.id}] ${inv.date} · ${inv.plan} 플랜 · 결제금액 ${inv.amount} (${inv.status})`);
}

function openCardModal() {
  document.getElementById('card-modal').classList.remove('hidden');
}

function closeCardModal() {
  document.getElementById('card-modal').classList.add('hidden');
}

function saveCorporateCard() {
  const rawNum = document.getElementById('input-card-num').value.replace(/\s+/g, '');
  const exp = document.getElementById('input-card-exp').value.trim() || '08/30';
  const holder = document.getElementById('input-card-holder').value.trim() || 'ACME FINTECH KOREA';
  const billEmail = document.getElementById('input-billing-email').value.trim() || 'finance@acme-fintech.kr';

  if (rawNum.length < 12) {
    showToast('유효한 카드 번호를 입력해 주세요.', 'error');
    return;
  }
  const last4 = rawNum.slice(-4);
  document.getElementById('card-number-display').textContent = `•••• •••• •••• ${last4}`;
  document.getElementById('card-expiry-display').textContent = `EXP ${exp}`;
  document.getElementById('card-holder-display').textContent = holder.toUpperCase();
  document.getElementById('billing-email-display').textContent = billEmail;
  closeCardModal();
  pushAdminAudit('UPDATE_PAYMENT_CARD', `Ending in ${last4} (${billEmail})`);
  showToast(`법인 카드(끝자리 ${last4}) 및 청구 이메일이 저장되었습니다.`);
}

window.addEventListener('DOMContentLoaded', () => {
  renderActiveSessions();
  renderTeamMembers();
  renderBillingPlans();
  applyPlanUsage(sessionState.plan);
  renderInvoices();
  loadApiKeys();
  const tab = new URLSearchParams(location.search).get('tab');
  if (tab) switchMemberTab(tab);
});
