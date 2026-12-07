<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="auth"/>
<c:set var="pageTitle" value="로그인 / 가입"/>
<c:set var="pageScripts" value="auth"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-auth">
      <div class="max-w-4xl mx-auto bg-surface border border-borderDark shadow-editorial overflow-hidden">
        <div class="grid grid-cols-1 md:grid-cols-12">
          <div class="md:col-span-5 bg-ink text-white p-6 flex flex-col justify-between space-y-6">
            <div class="space-y-3">
              <span class="font-mono text-[10px] px-2 py-0.5 bg-signal text-white font-bold uppercase">06 // AUTH &amp; ONBOARDING</span>
              <h2 class="text-2xl font-bold leading-tight">VERIGATE 워크스페이스 인증 및 프로비저닝</h2>
              <p class="font-mono text-xs text-slate-300 leading-relaxed">
                로그인, 신규 테넌트 조직 생성 및 스타터 API Key 발급, 역할별 데모 전환을 지원합니다.
              </p>
            </div>
            <div class="space-y-2 font-mono text-xs">
              <div class="text-[10px] text-blue-300 font-bold uppercase">DEMO QUICK LOGIN</div>
              <button onclick="demoLogin('ORG_ADMIN')" class="w-full p-2.5 text-left bg-white/10 hover:bg-signal border border-white/15 cursor-pointer transition-colors">
                <div class="font-bold">1. 조직 관리자 (ORG_ADMIN)</div>
                <div class="text-[10px] text-slate-300">jihoon.seo@acme-fintech.kr</div>
              </button>
              <button onclick="demoLogin('DEVELOPER')" class="w-full p-2.5 text-left bg-white/10 hover:bg-signal border border-white/15 cursor-pointer transition-colors">
                <div class="font-bold">2. 개발자 멤버 (DEVELOPER)</div>
                <div class="text-[10px] text-slate-300">minsu.kim@acme-fintech.kr</div>
              </button>
              <button onclick="demoLogin('PLATFORM_OPS')" class="w-full p-2.5 text-left bg-white/10 hover:bg-signal border border-white/15 cursor-pointer transition-colors">
                <div class="font-bold">3. 플랫폼 운영자 (PLATFORM_OPS)</div>
                <div class="text-[10px] text-slate-300">ops@verigate.io</div>
              </button>
            </div>
          </div>

          <div class="md:col-span-7 p-6 sm:p-8 space-y-6">
            <div class="flex border border-borderDark bg-surfaceAlt divide-x divide-borderLight font-mono text-xs">
              <button onclick="switchAuthMode('login')" id="auth-mode-login" class="flex-1 py-2.5 bg-ink text-white font-bold cursor-pointer">로그인</button>
              <button onclick="switchAuthMode('signup')" id="auth-mode-signup" class="flex-1 py-2.5 text-ink hover:bg-white font-bold cursor-pointer">회원가입</button>
              <button onclick="switchAuthMode('recovery')" id="auth-mode-recovery" class="flex-1 py-2.5 text-ink hover:bg-white font-bold cursor-pointer">비밀번호 찾기</button>
            </div>

            <div class="grid grid-cols-2 gap-2 font-mono text-xs">
              <button type="button" onclick="ssoQuickLogin('GitHub OAuth')" class="py-2 px-3 bg-surfaceAlt hover:bg-ink hover:text-white border border-borderLight font-bold cursor-pointer transition-colors">GitHub로 계속하기</button>
              <button type="button" onclick="ssoQuickLogin('Google Workspace SSO')" class="py-2 px-3 bg-surfaceAlt hover:bg-ink hover:text-white border border-borderLight font-bold cursor-pointer transition-colors">Google SSO 로그인</button>
            </div>

            <!-- Login Form -->
            <form id="auth-login-form" method="post" action="${ctx}/auth/login" class="space-y-4 font-mono text-xs">
              <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
              <c:if test="${param.error != null}"><div class="p-2.5 border border-crimsonErr bg-[#FEF2F2] text-crimsonErr font-bold">이메일 또는 비밀번호가 올바르지 않습니다.</div></c:if>
              <c:if test="${param.logout != null}"><div class="p-2.5 border border-borderLight bg-surfaceAlt text-ink font-bold">로그아웃되었습니다.</div></c:if>
              <c:if test="${not empty signupError}"><div class="p-2.5 border border-crimsonErr bg-[#FEF2F2] text-crimsonErr font-bold"><c:out value="${signupError}"/></div></c:if>
              <div>
                <label class="block font-bold text-ink mb-1">워크스페이스 이메일</label>
                <input id="login-email" name="email" type="email" autocomplete="username" required class="w-full px-3 py-2.5 bg-surfaceAlt border border-borderLight text-ink" />
              </div>
              <div>
                <div class="flex items-center justify-between mb-1">
                  <label class="font-bold text-ink">비밀번호</label>
                  <button type="button" onclick="switchAuthMode('recovery')" class="text-[11px] text-signal hover:underline cursor-pointer">비밀번호를 잊으셨나요?</button>
                </div>
                <input id="login-password" name="password" type="password" autocomplete="current-password" required class="w-full px-3 py-2.5 bg-surfaceAlt border border-borderLight text-ink" />
              </div>
              <div>
                <label class="block font-bold text-ink mb-1">2FA TOTP 코드 (활성화된 경우 6자리)</label>
                <input id="login-otp" name="otp" type="text" inputmode="numeric" placeholder="예: 482910" maxlength="6" class="w-full px-3 py-2.5 bg-surfaceAlt border border-borderLight text-ink" />
              </div>
              <button type="submit" class="w-full py-3 bg-signal hover:bg-signalHover text-white font-bold uppercase cursor-pointer">워크스페이스 로그인 →</button>
            </form>

            <!-- Sign-up Form -->
            <form id="auth-signup-form" method="post" action="${ctx}/auth/signup" class="hidden space-y-4 font-mono text-xs">
              <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
              <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label class="block font-bold text-ink mb-1">조직 / 워크스페이스 이름 *</label>
                  <input id="signup-org" name="orgName" type="text" placeholder="예: nova-security-lab" required class="w-full px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
                </div>
                <div>
                  <label class="block font-bold text-ink mb-1">담당자 이름 *</label>
                  <input id="signup-name" name="displayName" type="text" placeholder="예: 박하은" required class="w-full px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
                </div>
              </div>
              <div>
                <label class="block font-bold text-ink mb-1">개발자 이메일 *</label>
                <input id="signup-email" name="email" type="email" autocomplete="username" placeholder="haeun.park@nova-sec.io" required class="w-full px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
              </div>
              <div>
                <label class="block font-bold text-ink mb-1">비밀번호 *</label>
                <input id="signup-password" name="password" oninput="updatePasswordStrength()" type="password" autocomplete="new-password" minlength="10" placeholder="영문/숫자/특수문자 포함 10자 이상" required class="w-full px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
                <div class="mt-1.5 flex items-center justify-between text-[11px]">
                  <span class="text-inkMuted">비밀번호 강도:</span>
                  <span id="pw-strength-label" class="font-bold text-inkMuted">입력 대기</span>
                </div>
                <div class="w-full h-1.5 bg-surfaceAlt border border-borderLight mt-1">
                  <div id="pw-strength-bar" class="h-full bg-signal transition-all" style="width: 0%"></div>
                </div>
              </div>
              <label class="flex items-start gap-2 p-2.5 bg-surfaceAlt border border-borderLight cursor-pointer">
                <input id="signup-agree" name="agree" value="true" type="checkbox" required class="accent-signal mt-0.5" />
                <span class="text-[11px] text-ink leading-relaxed">
                  VERIGATE <button type="button" onclick="openLegalModal('terms')" class="underline text-signal font-bold">서비스 이용약관</button>,
                  <button type="button" onclick="openLegalModal('privacy')" class="underline text-signal font-bold">데이터 처리방침(DPA)</button> 및 외부 대상 스캔 시 SSRF/허가 범위 준수 서약에 동의합니다.
                </span>
              </label>
              <button type="submit" class="w-full py-3 bg-ink hover:bg-signal text-white font-bold uppercase tracking-wider border border-borderDark cursor-pointer transition-colors">
                조직 생성 및 스타터 API Key 발급 →
              </button>
            </form>

            <form id="auth-recovery-form" onsubmit="handleRecoverySubmit(event)" class="hidden space-y-4 font-mono text-xs">
              <div>
                <label class="block font-bold text-ink mb-1">가입된 이메일</label>
                <div class="flex gap-2">
                  <input id="recovery-email" type="email" value="jihoon.seo@acme-fintech.kr" required class="flex-1 px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
                  <button type="button" onclick="sendRecoveryCode()" class="px-3 py-2 bg-ink text-white font-bold cursor-pointer">코드 발송</button>
                </div>
              </div>
              <div>
                <label class="block font-bold text-ink mb-1">6자리 인증 코드</label>
                <input id="recovery-code" type="text" placeholder="839201" maxlength="6" required class="w-full px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
              </div>
              <div>
                <label class="block font-bold text-ink mb-1">새 비밀번호</label>
                <input id="recovery-new-pw" type="password" placeholder="8자 이상" required class="w-full px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
              </div>
              <button type="submit" class="w-full py-3 bg-signal hover:bg-signalHover text-white font-bold uppercase cursor-pointer">비밀번호 재설정 →</button>
            </form>
          </div>
        </div>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>

<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
