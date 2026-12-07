<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="architecture"/>
<c:set var="pageTitle" value="아키텍처 & 격리"/>
<c:set var="pageScripts" value="architecture"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-arch" class="space-y-6">
      <div class="bg-surface border border-borderDark p-6 shadow-card space-y-4">
        <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div>
            <span class="font-mono text-xs font-bold text-signal uppercase">02 // SYSTEM ARCHITECTURE &amp; ISOLATION</span>
            <h2 class="text-2xl sm:text-3xl font-bold text-ink mt-0.5">Spring Framework 6.2 Modular Monolith &amp; 보안 격리 구조</h2>
            <p class="text-sm text-inkMuted mt-1">4가지 트래픽 시나리오를 실행하여 보안 필터와 테넌트 격리 경계를 시각적으로 확인하세요.</p>
          </div>
          <button onclick="resetArchSimulation()" class="self-start px-3.5 py-1.5 bg-surfaceAlt hover:bg-slate-200 border border-borderDark font-mono text-xs font-semibold text-ink cursor-pointer">
            초기화
          </button>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-2.5 pt-2 border-t border-borderLight">
          <button onclick="runFlowSimulation('valid')" class="p-3 text-left bg-surfaceAlt hover:border-emeraldOp border border-borderLight transition-colors cursor-pointer">
            <div class="font-mono text-[11px] font-bold text-emeraldOp">FLOW 01 · 정상 요청</div>
            <div class="text-xs font-semibold text-ink mt-0.5">Tenant A 유효 API Key 호출</div>
            <div class="font-mono text-[10px] text-inkMuted mt-1">→ 200 OK · 감사 로그 기록</div>
          </button>
          <button onclick="runFlowSimulation('cross-tenant')" class="p-3 text-left bg-surfaceAlt hover:border-crimsonErr border border-borderLight transition-colors cursor-pointer">
            <div class="font-mono text-[11px] font-bold text-crimsonErr">FLOW 02 · 타 테넌트 접근</div>
            <div class="text-xs font-semibold text-ink mt-0.5">Tenant A 키로 Tenant B 조회</div>
            <div class="font-mono text-[10px] text-inkMuted mt-1">→ 403 TENANT_ACCESS_DENIED</div>
          </button>
          <button onclick="runFlowSimulation('ssrf')" class="p-3 text-left bg-surfaceAlt hover:border-crimsonErr border border-borderLight transition-colors cursor-pointer">
            <div class="font-mono text-[11px] font-bold text-crimsonErr">FLOW 03 · SSRF 공격 프로브</div>
            <div class="text-xs font-semibold text-ink mt-0.5">169.254.169.254 / localhost</div>
            <div class="font-mono text-[10px] text-inkMuted mt-1">→ 422 SSRF_TARGET_BLOCKED</div>
          </button>
          <button onclick="runFlowSimulation('replay')" class="p-3 text-left bg-surfaceAlt hover:border-crimsonErr border border-borderLight transition-colors cursor-pointer">
            <div class="font-mono text-[11px] font-bold text-crimsonErr">FLOW 04 · 웹훅 재전송 공격</div>
            <div class="text-xs font-semibold text-ink mt-0.5">만료 Timestamp / 중복 Nonce</div>
            <div class="font-mono text-[10px] text-inkMuted mt-1">→ 401 REPLAY_DETECTED</div>
          </button>
        </div>

        <div id="sim-status-banner" class="hidden p-3.5 border font-mono text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div id="sim-status-text" class="font-bold"></div>
          <div id="sim-status-code" class="px-2.5 py-0.5 bg-ink text-white self-start sm:self-auto"></div>
        </div>
      </div>

      <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div class="lg:col-span-8 space-y-3">
          <div onclick="selectArchNode('clients')" id="node-clients" class="arch-node cursor-pointer bg-surface border border-borderLight p-4 shadow-card">
            <div class="flex items-center justify-between font-mono text-xs mb-2">
              <span class="text-signal font-bold">TIER 01 · EXTERNAL CONSUMERS</span>
              <span class="text-inkMuted">HTTPS / TLS 1.3 · REST JSON</span>
            </div>
            <div class="grid grid-cols-3 gap-2 font-mono text-xs text-center">
              <div class="p-2 bg-surfaceAlt border border-borderLight">외부 파트너 서버</div>
              <div class="p-2 bg-surfaceAlt border border-borderLight">CI/CD 보안 파이프라인</div>
              <div class="p-2 bg-surfaceAlt border border-borderLight">Webhook 발신 서버</div>
            </div>
          </div>

          <div class="text-center font-mono text-[11px] text-inkMuted">↓ X-API-Key &amp; Tenant Context ↓</div>

          <div onclick="selectArchNode('gateway')" id="node-gateway" class="arch-node selected cursor-pointer bg-surface border border-borderLight p-4 shadow-card">
            <div class="flex items-center justify-between font-mono text-xs mb-3">
              <span class="text-signal font-bold">TIER 02 · API ACCESS LAYER</span>
              <span class="text-inkMuted">AUTH · RATE LIMIT · SSRF · REPLAY</span>
            </div>
            <div class="grid grid-cols-2 sm:grid-cols-4 gap-2 font-mono text-xs">
              <div id="gate-auth" class="p-2.5 bg-surfaceAlt border border-borderLight">
                <div class="font-bold text-ink">1. API Key Auth</div>
                <div class="text-[11px] text-inkMuted mt-0.5">SHA-256 해시 검증</div>
              </div>
              <div id="gate-rate" class="p-2.5 bg-surfaceAlt border border-borderLight">
                <div class="font-bold text-ink">2. Rate Limiter</div>
                <div class="text-[11px] text-inkMuted mt-0.5">API Key별 분당 한도 (인메모리)</div>
              </div>
              <div id="gate-ssrf" class="p-2.5 bg-surfaceAlt border border-borderLight">
                <div class="font-bold text-ink">3. SSRF Guard</div>
                <div class="text-[11px] text-inkMuted mt-0.5">내부/사설 IP 차단</div>
              </div>
              <div id="gate-idem" class="p-2.5 bg-surfaceAlt border border-borderLight">
                <div class="font-bold text-ink">4. Ownership &amp; Replay</div>
                <div class="text-[11px] text-inkMuted mt-0.5">테넌트 소유권 · Nonce(예정)</div>
              </div>
            </div>
          </div>

          <div class="text-center font-mono text-[11px] text-inkMuted">↓ Modular Monolith Public Service Boundary ↓</div>

          <div class="bg-surface border border-borderDark p-4 shadow-card space-y-3">
            <div class="flex items-center justify-between font-mono text-xs border-b border-borderLight pb-2">
              <span class="text-ink font-bold">TIER 03 · 6 DOMAIN MODULES</span>
              <span class="text-emeraldOp font-semibold">모듈 경계 준수</span>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
              <div onclick="selectArchNode('mod-domain')" id="node-mod-domain" class="arch-node cursor-pointer p-3 bg-surfaceAlt border border-borderLight">
                <div class="font-mono text-[10px] font-bold text-signal">01 · MVP</div>
                <div class="font-bold text-sm text-ink mt-0.5">Domain Security</div>
                <div class="text-xs text-inkMuted mt-0.5">TLS · DNS · 헤더 진단</div>
              </div>
              <div onclick="selectArchNode('mod-reliability')" id="node-mod-reliability" class="arch-node cursor-pointer p-3 bg-surfaceAlt border border-borderLight">
                <div class="font-mono text-[10px] font-bold text-signal">02 · MVP</div>
                <div class="font-bold text-sm text-ink mt-0.5">API Reliability</div>
                <div class="text-xs text-inkMuted mt-0.5">가용성 · 지연 프로빙</div>
              </div>
              <div onclick="selectArchNode('mod-secret')" id="node-mod-secret" class="arch-node cursor-pointer p-3 bg-surfaceAlt border border-borderLight">
                <div class="font-mono text-[10px] font-bold text-signal">03 · MVP</div>
                <div class="font-bold text-sm text-ink mt-0.5">Secret Detector</div>
                <div class="text-xs text-inkMuted mt-0.5">토큰·키 유출 스캔</div>
              </div>
              <div onclick="selectArchNode('mod-webhook')" id="node-mod-webhook" class="arch-node cursor-pointer p-3 bg-surfaceAlt border border-borderLight">
                <div class="font-mono text-[10px] font-bold text-signal">04 · MVP</div>
                <div class="font-bold text-sm text-ink mt-0.5">Webhook Security</div>
                <div class="text-xs text-inkMuted mt-0.5">서명 검증 · Replay 방어</div>
              </div>
              <div onclick="selectArchNode('mod-sentinel')" id="node-mod-sentinel" class="arch-node cursor-pointer p-3 bg-surfaceAlt border border-borderLight">
                <div class="font-mono text-[10px] font-bold text-amberWarn">05 · NEXORA</div>
                <div class="font-bold text-sm text-ink mt-0.5">SentinelOps</div>
                <div class="text-xs text-inkMuted mt-0.5">이상 탐지 · 이벤트</div>
              </div>
              <div onclick="selectArchNode('mod-security')" id="node-mod-security" class="arch-node cursor-pointer p-3 bg-surfaceAlt border border-borderLight">
                <div class="font-mono text-[10px] font-bold text-amberWarn">06 · NEXORA</div>
                <div class="font-bold text-sm text-ink mt-0.5">Security Policy</div>
                <div class="text-xs text-inkMuted mt-0.5">정책 평가 · 감사 로그</div>
              </div>
            </div>
          </div>

          <div class="text-center font-mono text-[11px] text-inkMuted">↓ WHERE tenant_id = :currentTenantId ↓</div>

          <div onclick="selectArchNode('infra')" id="node-infra" class="arch-node cursor-pointer bg-surface border border-borderLight p-4 shadow-card">
            <div class="flex items-center justify-between font-mono text-xs mb-2">
              <span class="text-signal font-bold">TIER 04 · SHARED INFRASTRUCTURE</span>
              <span class="text-inkMuted">H2 (POSTGRESQL 모드) · AUDIT</span>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-2 font-mono text-xs">
              <div class="p-2.5 bg-surfaceAlt border border-borderLight">
                <div class="font-bold text-ink">H2 · PostgreSQL 모드</div>
                <div class="text-[11px] text-inkMuted mt-0.5">tenant_id 단위 격리 · 운영은 PostgreSQL 16 예정</div>
              </div>
              <div class="p-2.5 bg-surfaceAlt border border-borderLight">
                <div class="font-bold text-ink">In-Memory Rate Limit</div>
                <div class="text-[11px] text-inkMuted mt-0.5">1분 고정 윈도우 · 운영은 Redis 7 예정</div>
              </div>
              <div class="p-2.5 bg-surfaceAlt border border-borderLight">
                <div class="font-bold text-ink">Audit Log</div>
                <div class="text-[11px] text-inkMuted mt-0.5">가입 · API 키 발급/폐기/교체 기록</div>
              </div>
            </div>
          </div>
        </div>

        <aside class="lg:col-span-4 bg-surface border border-borderDark p-5 shadow-editorial sticky top-24 space-y-4">
          <div class="flex items-center justify-between border-b border-borderLight pb-3 font-mono text-xs">
            <span class="text-signal font-bold uppercase">TECHNICAL INSPECTOR</span>
            <span id="inspector-badge" class="px-2.5 py-0.5 bg-blue-50 text-signal font-semibold">TIER 02</span>
          </div>
          <div>
            <h3 id="inspector-title" class="text-lg font-bold text-ink">API Access Layer (Gateway)</h3>
            <p id="inspector-subtitle" class="text-xs text-inkMuted mt-0.5">인증 · 요청 제한 · SSRF 방어 관문</p>
          </div>
          <p id="inspector-desc" class="text-sm text-inkMuted leading-relaxed">
            모든 외부 요청이 비즈니스 모듈에 도달하기 전 통과하는 단일 보안 게이트웨이입니다. 발급된 API Key의 해시값을 검증하여 요청 주체의 테넌트 컨텍스트를 확정합니다.
          </p>
          <div class="p-3 bg-surfaceAlt border border-borderLight font-mono text-xs space-y-1">
            <div class="font-bold text-ink">SECURITY &amp; ISOLATION POLICY</div>
            <div id="inspector-policy" class="text-inkMuted leading-relaxed">• 원문 API Key 미저장 (SHA-256 해시 대조)<br/>• 사설 IP/내부망 호출 차단</div>
          </div>
          <code id="inspector-endpoint" class="block p-2.5 bg-ink text-blue-200 font-mono text-xs overflow-x-auto">
            Header: X-API-Key: vg_live_***
          </code>
          <div class="flex items-center justify-between pt-2 border-t border-borderLight font-mono text-xs">
            <span class="text-inkMuted">OWNER:</span>
            <span id="inspector-owner" class="font-bold text-ink">역할 A (인증/게이트웨이/포털)</span>
          </div>
        </aside>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>

<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
