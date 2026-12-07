<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="admin"/>
<c:set var="pageTitle" value="관리자 콘솔"/>
<c:set var="pageScripts" value="admin"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-admin">
      <div class="bg-surface border border-borderDark shadow-editorial overflow-hidden">
        <div class="bg-ink text-white px-4 sm:px-6 py-3.5 flex flex-wrap items-center justify-between gap-3">
          <div class="flex items-center gap-3">
            <span class="font-mono text-xs px-2 py-0.5 bg-signal text-white font-bold">PLATFORM OPS ADMIN</span>
            <span class="font-bold text-base">VERIGATE 중앙 운영 및 보안 정책 제어 콘솔</span>
          </div>
          <span id="admin-role-indicator" class="font-mono text-xs text-blue-200">ACTIVE OPERATOR: 서지훈 (ORG_ADMIN)</span>
        </div>

        <div class="p-4 sm:p-6 bg-surfaceAlt border-b border-borderLight flex flex-wrap gap-1.5 font-mono text-xs">
          <button onclick="switchAdminTab('tenants')" id="atab-tenants" class="px-3 py-1.5 bg-ink text-white font-bold cursor-pointer">01. 테넌트 디렉토리</button>
          <button onclick="switchAdminTab('abuse')" id="atab-abuse" class="px-3 py-1.5 bg-surface text-ink hover:bg-white border border-borderLight font-semibold cursor-pointer">02. 전역 키 &amp; 남용 제어</button>
          <button onclick="switchAdminTab('rules')" id="atab-rules" class="px-3 py-1.5 bg-surface text-ink hover:bg-white border border-borderLight font-semibold cursor-pointer">03. 보안 · 탐지 룰셋</button>
          <button onclick="switchAdminTab('health')" id="atab-health" class="px-3 py-1.5 bg-surface text-ink hover:bg-white border border-borderLight font-semibold cursor-pointer">04. 시스템 헬스 &amp; 감사 로그</button>
        </div>

        <div class="p-5 sm:p-7 space-y-6">
          <div id="admin-tenants" class="space-y-4">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div>
                <h3 class="text-xl font-bold text-ink">고객 테넌트(Organization) 관리</h3>
                <p class="text-xs text-inkMuted mt-0.5">테넌트 상태 전환 및 격리 정책을 확인합니다.</p>
              </div>
              <input id="admin-tenant-search" oninput="renderAdminTenants()" type="text" placeholder="테넌트명 또는 tenant_id 검색..." class="px-3 py-2 bg-surfaceAlt border border-borderLight font-mono text-xs" />
            </div>
            <div class="border border-borderLight overflow-x-auto">
              <table class="w-full text-left font-mono text-xs">
                <thead class="bg-surfaceAlt border-b border-borderLight text-[11px] text-inkMuted">
                  <tr>
                    <th class="py-2.5 px-3">TENANT ID / ORG</th>
                    <th class="py-2.5 px-3">PLAN</th>
                    <th class="py-2.5 px-3">ISOLATION</th>
                    <th class="py-2.5 px-3">DAILY QUOTA</th>
                    <th class="py-2.5 px-3">STATUS</th>
                    <th class="py-2.5 px-3 text-right">ADMIN ACTIONS</th>
                  </tr>
                </thead>
                <tbody id="admin-tenants-tbody" class="divide-y divide-borderLight"></tbody>
              </table>
            </div>
          </div>

          <div id="admin-abuse" class="hidden space-y-4">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <div>
                <h3 class="text-xl font-bold text-ink">전역 API Key 모니터링 및 이상 트래픽 차단</h3>
                <p class="text-xs text-inkMuted mt-0.5">이상 트래픽 키를 즉시 Lock 또는 해제할 수 있습니다.</p>
              </div>
              <select id="admin-key-filter" onchange="renderAdminGlobalKeys()" class="px-3 py-2 bg-surfaceAlt border border-borderLight font-mono text-xs font-bold">
                <option value="ALL">ALL KEYS</option>
                <option value="ACTIVE">ACTIVE</option>
                <option value="LOCKED">LOCKED</option>
                <option value="REVOKED">REVOKED</option>
              </select>
            </div>
            <div class="border border-borderLight overflow-x-auto">
              <table class="w-full text-left font-mono text-xs">
                <thead class="bg-surfaceAlt border-b border-borderLight text-[11px] text-inkMuted">
                  <tr>
                    <th class="py-2.5 px-3">KEY PREFIX</th>
                    <th class="py-2.5 px-3">TENANT</th>
                    <th class="py-2.5 px-3">RPM SPIKE</th>
                    <th class="py-2.5 px-3">ABUSE SCORE</th>
                    <th class="py-2.5 px-3">STATE</th>
                    <th class="py-2.5 px-3 text-right">CONTROL</th>
                  </tr>
                </thead>
                <tbody id="admin-keys-tbody" class="divide-y divide-borderLight"></tbody>
              </table>
            </div>
          </div>

          <div id="admin-rules" class="hidden space-y-5">
            <div id="admin-rules-grid" class="grid grid-cols-1 md:grid-cols-2 gap-4 font-mono text-xs"></div>
            <div class="border border-borderLight bg-surfaceAlt p-4 space-y-3 font-mono text-xs">
              <div class="font-bold text-ink">RULE ENGINE DRY-RUN TESTER</div>
              <div class="flex flex-col sm:flex-row gap-2">
                <input id="rule-test-input" type="text" value="http://169.254.169.254/latest/meta-data/" class="flex-1 px-3 py-2 bg-surface border border-borderLight text-ink" />
                <button onclick="runRuleDryTest()" class="px-4 py-2 bg-signal text-white font-bold cursor-pointer">룰 시뮬레이션 실행</button>
              </div>
              <div id="rule-test-result" class="p-2.5 bg-ink text-emerald-300">대기 중: URL 또는 시크릿 문자열을 테스트하세요.</div>
            </div>
          </div>

          <div id="admin-health" class="hidden space-y-6">
            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 font-mono text-xs">
              <div class="p-4 bg-surfaceAlt border border-borderLight">
                <div class="text-[11px] text-inkMuted">MODULAR MONOLITH JVM</div>
                <div class="text-xl font-bold text-emeraldOp mt-1">UP · Heap 54%</div>
              </div>
              <div class="p-4 bg-surfaceAlt border border-borderLight">
                <div class="text-[11px] text-inkMuted">H2 DB (POSTGRESQL 모드)</div>
                <div class="text-xl font-bold text-ink mt-1">1.8ms Query</div>
              </div>
              <div class="p-4 bg-surfaceAlt border border-borderLight">
                <div class="text-[11px] text-inkMuted">IN-MEMORY RATE LIMIT</div>
                <div class="text-xl font-bold text-ink mt-1">0.6ms RTT</div>
              </div>
              <div class="p-4 bg-surfaceAlt border border-borderLight">
                <div class="text-[11px] text-inkMuted">ASYNC PROBE QUEUE</div>
                <div class="text-xl font-bold text-ink mt-1">12 Jobs Pending</div>
              </div>
            </div>

            <div class="border border-borderLight">
              <div class="px-4 py-3 bg-surfaceAlt border-b border-borderLight font-mono text-xs font-bold">PLATFORM ADMIN AUDIT LOG</div>
              <div class="overflow-x-auto">
                <table class="w-full text-left font-mono text-xs">
                  <thead class="bg-paper border-b border-borderLight text-[11px] text-inkMuted">
                    <tr>
                      <th class="py-2 px-3">TIMESTAMP</th>
                      <th class="py-2 px-3">OPERATOR</th>
                      <th class="py-2 px-3">ACTION</th>
                      <th class="py-2 px-3">TARGET</th>
                    </tr>
                  </thead>
                  <tbody id="admin-audit-tbody" class="divide-y divide-borderLight"></tbody>
                </table>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>

<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
