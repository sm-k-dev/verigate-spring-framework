<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="member"/>
<c:set var="pageTitle" value="회원 & 결제"/>
<c:set var="pageScripts" value="keys,member"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-member">
      <div class="bg-surface border border-borderDark shadow-editorial overflow-hidden">
        <div class="bg-surfaceAlt border-b border-borderDark px-4 sm:px-6 py-4 flex flex-col lg:flex-row lg:items-center justify-between gap-3">
          <div>
            <span class="font-mono text-xs font-bold text-signal uppercase">04 // MEMBER &amp; ORGANIZATION WORKSPACE</span>
            <h2 class="text-2xl font-bold text-ink mt-0.5">회원 계정 · 팀 권한(RBAC) · API 키 · 요금제 및 청구</h2>
          </div>
          <div class="flex flex-wrap gap-1.5 font-mono text-xs">
            <button onclick="switchMemberTab('profile')" id="mtab-profile" class="px-3 py-1.5 bg-ink text-white font-bold cursor-pointer">01. 프로필 &amp; 2FA</button>
            <button onclick="switchMemberTab('team')" id="mtab-team" class="px-3 py-1.5 bg-surface text-ink hover:bg-white border border-borderLight font-semibold cursor-pointer">02. 팀원 &amp; RBAC</button>
            <button onclick="switchMemberTab('keys')" id="mtab-keys" class="px-3 py-1.5 bg-surface text-ink hover:bg-white border border-borderLight font-semibold cursor-pointer">03. API 키 생명주기</button>
            <button onclick="switchMemberTab('billing')" id="mtab-billing" class="px-3 py-1.5 bg-surface text-ink hover:bg-white border border-borderLight font-semibold cursor-pointer">04. 요금제 &amp; 결제/청구</button>
          </div>
        </div>

        <div class="p-5 sm:p-7 space-y-6">
          <div id="member-profile" class="space-y-6">
            <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 font-mono text-xs">
              <div class="lg:col-span-6 border border-borderLight bg-surfaceAlt p-5 space-y-4">
                <div class="font-bold text-sm text-ink border-b border-borderLight pb-2 flex items-center justify-between">
                  <span>ACCOUNT PROFILE &amp; ALERTS</span>
                  <span id="member-profile-role" class="px-2 py-0.5 bg-signal text-white text-[10px]">ORG_ADMIN</span>
                </div>
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label class="text-[11px] text-inkMuted block mb-1">이름</label>
                    <input id="profile-name-input" type="text" value="서지훈" class="w-full px-3 py-2 bg-surface border border-borderLight text-ink font-semibold" />
                  </div>
                  <div>
                    <label class="text-[11px] text-inkMuted block mb-1">직책</label>
                    <input id="profile-title-input" type="text" value="Lead Security Platform Engineer" class="w-full px-3 py-2 bg-surface border border-borderLight text-ink" />
                  </div>
                </div>
                <div>
                  <label class="text-[11px] text-inkMuted block mb-1">이메일</label>
                  <div class="flex gap-2">
                    <input id="profile-email-input" type="email" value="jihoon.seo@acme-fintech.kr" class="flex-1 px-3 py-2 bg-surface border border-borderLight text-ink" />
                    <span class="px-3 py-2 bg-emerald-50 text-emeraldOp border border-emerald-200 font-bold flex items-center">✓ 인증됨</span>
                  </div>
                </div>
                <button onclick="saveMemberProfile()" class="px-4 py-2 bg-ink hover:bg-signal text-white font-bold cursor-pointer">프로필 저장</button>
              </div>

              <div class="lg:col-span-6 border border-borderLight bg-surfaceAlt p-5 space-y-4">
                <div class="font-bold text-sm text-ink border-b border-borderLight pb-2 flex items-center justify-between">
                  <span>PASSWORD &amp; 2FA (TOTP)</span>
                  <span id="tfa-status-badge" class="px-2 py-0.5 bg-emeraldOp text-white text-[10px]">2FA ENABLED</span>
                </div>
                <div class="p-3 bg-surface border border-borderLight flex items-center justify-between gap-3">
                  <div>
                    <div class="font-bold text-ink">Authenticator App (TOTP)</div>
                    <div class="text-[11px] text-inkMuted mt-0.5">로그인 및 중요 보안 작업 시 OTP 검증</div>
                  </div>
                  <button onclick="toggleTwoFactor()" id="tfa-toggle-btn" class="px-3 py-1.5 bg-emeraldOp text-white font-bold cursor-pointer shrink-0">활성화됨 (끄기)</button>
                </div>
                <div class="space-y-2 pt-2 border-t border-borderLight">
                  <input id="pw-current-input" type="password" placeholder="현재 비밀번호" class="w-full px-3 py-2 bg-surface border border-borderLight text-ink" />
                  <div class="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <input id="pw-new-input" type="password" placeholder="새 비밀번호 (8자 이상)" class="w-full px-3 py-2 bg-surface border border-borderLight text-ink" />
                    <input id="pw-confirm-input" type="password" placeholder="새 비밀번호 확인" class="w-full px-3 py-2 bg-surface border border-borderLight text-ink" />
                  </div>
                  <button onclick="changeMemberPassword()" class="px-4 py-2 bg-signal hover:bg-signalHover text-white font-bold cursor-pointer">비밀번호 업데이트</button>
                </div>
              </div>
            </div>

            <div class="border border-borderLight">
              <div class="px-4 py-3 bg-surfaceAlt border-b border-borderLight font-mono text-xs font-bold text-ink">ACTIVE LOGIN SESSIONS</div>
              <div class="overflow-x-auto">
                <table class="w-full text-left font-mono text-xs">
                  <thead class="bg-paper border-b border-borderLight text-[11px] text-inkMuted">
                    <tr>
                      <th class="py-2.5 px-3">DEVICE / CLIENT</th>
                      <th class="py-2.5 px-3">IP ADDRESS</th>
                      <th class="py-2.5 px-3">LAST ACTIVE</th>
                      <th class="py-2.5 px-3 text-right">ACTION</th>
                    </tr>
                  </thead>
                  <tbody id="active-sessions-tbody" class="divide-y divide-borderLight"></tbody>
                </table>
              </div>
            </div>
          </div>

          <div id="member-team" class="hidden space-y-5">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-borderLight pb-4">
              <div>
                <h3 class="font-display text-xl font-bold text-ink">조직 멤버 및 역할 기반 접근 제어(RBAC)</h3>
                <p class="text-xs text-inkMuted mt-0.5">조직 관리자는 팀·결제·API 키를 모두 관리하고, 개발자는 API 키 발급과 로그 조회만 할 수 있습니다.</p>
              </div>
              <div class="flex flex-wrap gap-2 font-mono text-xs">
                <input id="invite-email-input" type="email" placeholder="colleague@acme-fintech.kr" class="px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
                <select id="invite-role-select" class="px-2.5 py-2 bg-surfaceAlt border border-borderLight text-ink font-bold">
                  <option value="DEVELOPER">개발자</option>
                  <option value="ORG_ADMIN">조직 관리자</option>
                </select>
                <button onclick="sendTeamInvite()" class="px-4 py-2 bg-signal text-white font-bold cursor-pointer">+ 초대 발송</button>
              </div>
            </div>
            <div class="border border-borderLight overflow-x-auto">
              <table class="w-full text-left font-mono text-xs">
                <thead class="bg-surfaceAlt border-b border-borderLight text-[11px] text-inkMuted">
                  <tr>
                    <th class="py-2.5 px-3">MEMBER</th>
                    <th class="py-2.5 px-3">STATUS</th>
                    <th class="py-2.5 px-3">ROLE</th>
                    <th class="py-2.5 px-3">2FA</th>
                    <th class="py-2.5 px-3 text-right">MANAGE</th>
                  </tr>
                </thead>
                <tbody id="team-members-tbody" class="divide-y divide-borderLight"></tbody>
              </table>
            </div>
          </div>

          <div id="member-keys" class="hidden space-y-5">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-borderLight pb-4">
              <div>
                <h3 class="text-xl font-bold text-ink">API Key 생명주기 · 로테이션 · 폐기</h3>
                <p class="text-xs text-inkMuted mt-0.5">신규 발급, 키 로테이션, 즉시 폐기를 수행합니다.</p>
              </div>
              <button onclick="openNewKeyModal()" class="px-4 py-2 bg-signal text-white font-mono text-xs font-bold cursor-pointer">+ 새 API Key 발급</button>
            </div>
            <div class="border border-borderLight overflow-x-auto">
              <table class="w-full text-left font-mono text-xs">
                <thead class="bg-surfaceAlt border-b border-borderLight text-[11px] text-inkMuted">
                  <tr>
                    <th class="py-2.5 px-3">KEY NAME</th>
                    <th class="py-2.5 px-3">PREFIX</th>
                    <th class="py-2.5 px-3">SCOPES</th>
                    <th class="py-2.5 px-3">EXPIRES</th>
                    <th class="py-2.5 px-3">STATUS</th>
                    <th class="py-2.5 px-3 text-right">LIFECYCLE ACTIONS</th>
                  </tr>
                </thead>
                <tbody id="member-keys-tbody" class="divide-y divide-borderLight"></tbody>
              </table>
            </div>
          </div>

          <div id="member-billing" class="hidden space-y-6">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-borderLight pb-4">
              <div>
                <h3 class="text-xl font-bold text-ink">요금제 · 월간 쿼터 · 결제수단 및 청구서</h3>
                <p class="text-xs text-inkMuted mt-0.5">구독 플랜 변경, 법인 카드 등록, 영수증 이력을 관리합니다.</p>
              </div>
              <span id="billing-current-plan-tag" class="px-3 py-1 bg-ink text-white font-mono text-xs font-bold self-start">CURRENT: PRO ($149/mo)</span>
            </div>

            <div id="billing-plans-grid" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4"></div>

            <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 font-mono text-xs">
              <div class="lg:col-span-6 border border-borderLight bg-surfaceAlt p-5 space-y-4">
                <div class="font-bold text-sm text-ink border-b border-borderLight pb-2 flex items-center justify-between">
                  <span>PAYMENT METHOD</span>
                  <button onclick="openCardModal()" class="px-2.5 py-1 bg-surface border border-borderDark hover:bg-white text-[11px] font-bold cursor-pointer">+ 카드 변경/등록</button>
                </div>
                <div class="p-4 bg-ink text-white space-y-2">
                  <div class="flex justify-between items-center">
                    <span class="text-blue-300 font-bold">CORPORATE VISA</span>
                    <span class="px-1.5 py-0.5 bg-emeraldOp text-white text-[10px]">DEFAULT</span>
                  </div>
                  <div id="card-number-display" class="text-base tracking-widest font-bold">•••• •••• •••• 4829</div>
                  <div class="flex justify-between text-[11px] text-slate-300">
                    <span id="card-holder-display">ACME FINTECH KOREA</span>
                    <span id="card-expiry-display">EXP 09/29</span>
                  </div>
                </div>
                <div class="text-[11px] text-inkMuted">청구 메일: <strong id="billing-email-display" class="text-ink">finance@acme-fintech.kr</strong></div>
              </div>

              <div class="lg:col-span-6 border border-borderLight bg-surfaceAlt p-5 space-y-4">
                <div class="font-bold text-sm text-ink border-b border-borderLight pb-2">CURRENT BILLING CYCLE USAGE</div>
                <div>
                  <div class="flex justify-between mb-1">
                    <span>월간 API 호출 쿼터</span>
                    <span id="billing-quota-text" class="font-bold text-ink">48,910 / 300,000 calls (16.3%)</span>
                  </div>
                  <div class="w-full h-3 bg-surface border border-borderLight">
                    <div id="billing-quota-bar" class="h-full bg-signal" style="width: 16.3%"></div>
                  </div>
                </div>
                <div class="grid grid-cols-2 gap-3 pt-2">
                  <div class="p-3 bg-surface border border-borderLight">
                    <div class="text-[10px] text-inkMuted">NEXT BILLING</div>
                    <div class="font-bold text-ink mt-0.5">2027-01-01</div>
                  </div>
                  <div class="p-3 bg-surface border border-borderLight">
                    <div class="text-[10px] text-inkMuted">ESTIMATED INVOICE</div>
                    <div id="billing-est-amount" class="font-bold text-emeraldOp mt-0.5">$149.00 USD</div>
                  </div>
                </div>
              </div>
            </div>

            <div class="border border-borderLight">
              <div class="px-4 py-3 bg-surfaceAlt border-b border-borderLight font-mono text-xs font-bold">INVOICE &amp; RECEIPT HISTORY</div>
              <div class="overflow-x-auto">
                <table class="w-full text-left font-mono text-xs">
                  <thead class="bg-paper border-b border-borderLight text-[11px] text-inkMuted">
                    <tr>
                      <th class="py-2.5 px-3">INVOICE ID</th>
                      <th class="py-2.5 px-3">DATE</th>
                      <th class="py-2.5 px-3">PLAN</th>
                      <th class="py-2.5 px-3">AMOUNT</th>
                      <th class="py-2.5 px-3">STATUS</th>
                      <th class="py-2.5 px-3 text-right">RECEIPT</th>
                    </tr>
                  </thead>
                  <tbody id="invoices-tbody" class="divide-y divide-borderLight"></tbody>
                </table>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>
<%@ include file="/WEB-INF/views/fragments/key-modal.jspf" %>
<%@ include file="/WEB-INF/views/fragments/card-modal.jspf" %>
<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
