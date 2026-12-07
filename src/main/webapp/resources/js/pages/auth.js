/*
 * VERIGATE — auth page script
 * Login and sign-up are real form posts handled by Spring Security (/auth/login) and
 * SignupController (/auth/signup). Only the tab switching, password meter and the
 * (not yet wired) recovery / SSO flows stay client-side.
 */
function switchAuthMode(mode) {
  const forms = { login: 'auth-login-form', signup: 'auth-signup-form', recovery: 'auth-recovery-form' };
  Object.entries(forms).forEach(([m, formId]) => {
    const active = m === mode;
    document.getElementById(formId).classList.toggle('hidden', !active);
    document.getElementById(`auth-mode-${m}`).className = active
      ? 'flex-1 py-2.5 bg-ink text-white font-bold cursor-pointer'
      : 'flex-1 py-2.5 text-ink hover:bg-surfaceAlt font-bold cursor-pointer';
  });
}

function updatePasswordStrength() {
  const val = document.getElementById('signup-password').value;
  const label = document.getElementById('pw-strength-label');
  const bar = document.getElementById('pw-strength-bar');
  let score = 0;
  if (val.length >= 8) score += 35;
  if (val.length >= 12) score += 25;
  if (/[A-Z]/.test(val) || /[0-9]/.test(val)) score += 20;
  if (/[^A-Za-z0-9]/.test(val)) score += 20;

  bar.style.width = `${score}%`;
  if (score >= 80) {
    label.textContent = 'STRONG (보안 기준 충족)';
    label.className = 'font-bold text-emeraldOp';
    bar.className = 'h-full bg-emeraldOp transition-all';
  } else if (score >= 50) {
    label.textContent = 'MODERATE';
    label.className = 'font-bold text-amberWarn';
    bar.className = 'h-full bg-amberWarn transition-all';
  } else {
    label.textContent = val ? 'WEAK' : '입력 대기';
    label.className = 'font-bold text-crimsonErr';
    bar.className = 'h-full bg-crimsonErr transition-all';
  }
}

// TODO: spring-security-oauth2-client 를 추가하고 GitHub / Google registration 을 설정하면 실제 SSO 로 교체
function ssoQuickLogin(provider) {
  showToast(`${provider} 연동은 아직 구성되지 않았습니다. (OAuth2 Client 설정 필요)`, 'error');
}

// TODO: 메일 발송 + 일회용 토큰 테이블을 붙이면 실제 비밀번호 재설정 플로우로 교체
function sendRecoveryCode() {
  const email = document.getElementById('recovery-email').value.trim();
  if (!email) {
    showToast('이메일 주소를 입력해 주세요.', 'error');
    return;
  }
  showToast(`[데모] ${email} 주소로 인증 코드를 발송했다고 가정합니다. (메일 연동 미구현)`);
}

function handleRecoverySubmit(e) {
  e.preventDefault();
  showToast('[데모] 비밀번호 재설정은 아직 서버에 연결되지 않았습니다.', 'error');
}

/** Demo quick login — only works when the server exposes the demo password (dev profile). */
const DEMO_ACCOUNTS = {
  ORG_ADMIN: 'jihoon.seo@acme-fintech.kr',
  DEVELOPER: 'minsu.kim@acme-fintech.kr',
  PLATFORM_OPS: 'ops@verigate.io'
};

function demoLogin(role) {
  if (!VG.demo.password) {
    showToast('데모 로그인이 비활성화되어 있습니다. (verigate.demo.enabled=false)', 'error');
    return;
  }
  switchAuthMode('login');
  document.getElementById('login-email').value = DEMO_ACCOUNTS[role];
  document.getElementById('login-password').value = VG.demo.password;
  document.getElementById('auth-login-form').submit();
}

window.addEventListener('DOMContentLoaded', () => {
  const mode = new URLSearchParams(location.search).get('mode') || document.body.dataset.authMode;
  if (mode) switchAuthMode(mode);
});
