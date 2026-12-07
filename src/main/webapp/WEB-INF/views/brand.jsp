<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="brand"/>
<c:set var="pageTitle" value="브랜드 & 랜딩"/>
<c:set var="pageScripts" value="brand"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-brand" class="space-y-12">

      <!-- Asymmetric Editorial Broadsheet Hero -->
      <div class="bg-surface border-t-4 border-b border-x border-borderDark p-6 sm:p-10 shadow-editorial">
        <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
          <div class="lg:col-span-7 space-y-5 lg:pr-6 lg:border-r lg:border-borderLight">
            <div class="flex items-center justify-between font-mono text-[11px] text-signal font-bold uppercase tracking-wider">
              <span>COVER STORY · SECURITY &amp; RELIABILITY API</span>
              <span>JAVA 21 · OPENAPI 3.1</span>
            </div>

            <h1 class="text-3xl sm:text-5xl font-bold tracking-tight text-ink leading-[1.12]">
              신뢰할 수 있는 API 검증,<br/>
              <span class="text-signal underline decoration-2 underline-offset-4">하나의 게이트웨이</span>에서<br/>
              시작하세요.
            </h1>

            <p class="text-base text-inkMuted leading-relaxed">
              VERIGATE는 기존 NEXORA의 보안 관제·정책 핵심 모듈에 도메인 TLS/DNS 진단, 엔드포인트 신뢰성 프로빙, 시크릿 유출 탐지, 웹훅 서명 검증을 결합한 개발자 중심 보안 API 플랫폼입니다. 단일 <code class="font-mono text-xs bg-surfaceAlt px-1.5 py-0.5 border border-borderLight text-ink">X-API-Key</code>로 모든 검증 파이프라인을 호출하세요.
            </p>

            <div class="flex flex-wrap items-center gap-3 pt-1">
              <button onclick="openPortalSubView('keys')" class="px-5 py-2.5 bg-signal hover:bg-signalHover text-white text-sm font-semibold transition-colors cursor-pointer">
                API Key 즉시 발급하기 →
              </button>
              <button onclick="switchMainView('auth', { mode: 'signup' })" class="px-5 py-2.5 bg-ink hover:bg-signal text-white text-sm font-semibold transition-colors cursor-pointer">
                워크스페이스 가입하기
              </button>
              <button onclick="openPortalSubView('docs')" class="px-4 py-2.5 bg-surface hover:bg-surfaceAlt text-ink text-sm font-semibold border border-borderDark transition-colors cursor-pointer">
                OpenAPI 3.1 명세
              </button>
              <button onclick="switchMainView('arch')" class="px-3 py-2.5 text-ink hover:text-signal text-sm font-semibold underline underline-offset-4 cursor-pointer">
                격리 구조 검증
              </button>
            </div>

            <div class="grid grid-cols-3 gap-4 pt-5 border-t border-borderLight font-mono">
              <div>
                <div class="text-[11px] text-inkMuted">ARCHITECTURE</div>
                <div class="text-xs font-bold text-ink mt-0.5">Modular Monolith</div>
              </div>
              <div>
                <div class="text-[11px] text-inkMuted">TENANT ISOLATION</div>
                <div class="text-xs font-bold text-ink mt-0.5">Row-ID + SSRF Guard</div>
              </div>
              <div>
                <div class="text-[11px] text-inkMuted">GATEWAY P95</div>
                <div class="text-xs font-bold text-emeraldOp mt-0.5">34ms Overhead</div>
              </div>
            </div>
          </div>

          <!-- Right Editorial Quote + Live Specimen Code Sheet -->
          <div class="lg:col-span-5 space-y-4">
            <blockquote class="border-l-4 border-signal pl-4 py-2 bg-paper">
              <p class="text-sm font-medium text-ink leading-relaxed">
                “보안 검증은 배포 파이프라인 뒤에 숨겨진 체크리스트가 아니라, 매 요청마다 호출하는 명확한 API 계약이어야 합니다.”
              </p>
              <footer class="font-mono text-[11px] text-inkMuted mt-1">— VERIGATE ARCHITECTURE EDITORIAL</footer>
            </blockquote>

            <div class="bg-ink text-white border border-borderDark overflow-hidden shadow-card">
              <div class="flex flex-wrap items-center justify-between gap-1 px-4 py-2.5 bg-white/5 border-b border-white/10">
                <span class="font-mono text-[11px] text-blue-300 font-semibold">SPECIMEN · REQ / RES</span>
                <div class="flex flex-wrap gap-1">
                  <button onclick="setHeroSample('domain')" id="hero-tab-domain" class="px-2 py-0.5 font-mono text-[10px] bg-signal text-white font-semibold cursor-pointer">Domain</button>
                  <button onclick="setHeroSample('secret')" id="hero-tab-secret" class="px-2 py-0.5 font-mono text-[10px] bg-white/10 text-slate-300 hover:text-white cursor-pointer">Secret</button>
                  <button onclick="setHeroSample('webhook')" id="hero-tab-webhook" class="px-2 py-0.5 font-mono text-[10px] bg-white/10 text-slate-300 hover:text-white cursor-pointer">Webhook</button>
                  <button onclick="setHeroSample('sentinel')" id="hero-tab-sentinel" class="px-2 py-0.5 font-mono text-[10px] bg-white/10 text-slate-300 hover:text-white cursor-pointer">Sentinel</button>
                </div>
              </div>
              <div class="p-4 font-mono text-xs leading-relaxed overflow-x-auto space-y-3">
                <div>
                  <div class="text-slate-400 text-[10px] mb-1">// REQUEST</div>
                  <pre id="hero-req-code" class="text-blue-200 whitespace-pre-wrap"></pre>
                </div>
                <div class="border-t border-white/10 pt-3">
                  <div class="flex items-center justify-between text-[10px] mb-1">
                    <span id="hero-res-meta" class="text-slate-400">// RESPONSE (200 OK · 38ms)</span>
                    <span class="text-blue-300">QUOTA OK</span>
                  </div>
                  <pre id="hero-res-code" class="text-emerald-300 whitespace-pre-wrap"></pre>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 6 Core Security API Modules -->
      <div class="space-y-4">
        <div class="flex flex-col sm:flex-row sm:items-end justify-between gap-2 border-b-2 border-borderDark pb-3">
          <div>
            <span class="font-mono text-xs font-bold text-signal uppercase">INDEX 01 — 06</span>
            <h2 class="text-2xl font-bold text-ink mt-0.5">6대 보안 · 안정성 API 모듈 라인업</h2>
          </div>
          <p class="font-mono text-xs text-inkMuted">각 모듈에서 즉시 샌드박스를 실행할 수 있습니다</p>
        </div>
        <div id="landing-modules-grid" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4"></div>
      </div>

      <!-- VERIGATE Design System Tokens & Beta Tier Table -->
      <div class="bg-surface border border-borderDark p-6 sm:p-8 shadow-card space-y-8">
        <div class="border-b border-borderLight pb-4 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
          <div>
            <span class="font-mono text-xs font-bold text-signal uppercase">VERIGATE DESIGN SYSTEM</span>
            <h2 class="text-2xl font-bold text-ink mt-0.5">하이 콘트라스트 에디토리얼 컬러 &amp; 티어 규격</h2>
          </div>
          <span class="font-mono text-xs text-inkMuted">CLICK SWATCH TO COPY HEX</span>
        </div>

        <div class="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-3">
          <button onclick="copyText('#FAF9F6', 'HEX #FAF9F6')" class="text-left border border-borderLight bg-surfaceAlt p-3 hover:border-signal transition-colors cursor-pointer">
            <div class="w-full h-10 bg-[#FAF9F6] border border-borderDark mb-2"></div>
            <div class="text-xs font-bold text-ink">Editorial Paper</div>
            <div class="font-mono text-[11px] text-inkMuted">#FAF9F6</div>
          </button>
          <button onclick="copyText('#FFFFFF', 'HEX #FFFFFF')" class="text-left border border-borderLight bg-surfaceAlt p-3 hover:border-signal transition-colors cursor-pointer">
            <div class="w-full h-10 bg-[#FFFFFF] border border-borderLight mb-2"></div>
            <div class="text-xs font-bold text-ink">Pure Surface</div>
            <div class="font-mono text-[11px] text-inkMuted">#FFFFFF</div>
          </button>
          <button onclick="copyText('#0B192C', 'HEX #0B192C')" class="text-left border border-borderLight bg-surfaceAlt p-3 hover:border-signal transition-colors cursor-pointer">
            <div class="w-full h-10 bg-[#0B192C] mb-2"></div>
            <div class="text-xs font-bold text-ink">Navy Ink</div>
            <div class="font-mono text-[11px] text-inkMuted">#0B192C</div>
          </button>
          <button onclick="copyText('#1D4ED8', 'HEX #1D4ED8')" class="text-left border border-borderLight bg-surfaceAlt p-3 hover:border-signal transition-colors cursor-pointer">
            <div class="w-full h-10 bg-[#1D4ED8] mb-2"></div>
            <div class="text-xs font-bold text-ink">Cobalt Action</div>
            <div class="font-mono text-[11px] text-inkMuted">#1D4ED8</div>
          </button>
          <button onclick="copyText('#059669', 'HEX #059669')" class="text-left border border-borderLight bg-surfaceAlt p-3 hover:border-signal transition-colors cursor-pointer">
            <div class="w-full h-10 bg-[#059669] mb-2"></div>
            <div class="text-xs font-bold text-ink">Emerald Pass</div>
            <div class="font-mono text-[11px] text-inkMuted">#059669</div>
          </button>
          <button onclick="copyText('#D97706', 'HEX #D97706')" class="text-left border border-borderLight bg-surfaceAlt p-3 hover:border-signal transition-colors cursor-pointer">
            <div class="w-full h-10 bg-[#D97706] mb-2"></div>
            <div class="text-xs font-bold text-ink">Amber Flag</div>
            <div class="font-mono text-[11px] text-inkMuted">#D97706</div>
          </button>
          <button onclick="copyText('#E11D48', 'HEX #E11D48')" class="text-left border border-borderLight bg-surfaceAlt p-3 hover:border-signal transition-colors cursor-pointer">
            <div class="w-full h-10 bg-[#E11D48] mb-2"></div>
            <div class="text-xs font-bold text-ink">Rose Guard</div>
            <div class="font-mono text-[11px] text-inkMuted">#E11D48</div>
          </button>
        </div>

        <div class="border border-borderDark overflow-x-auto">
          <table class="w-full text-left font-mono text-xs">
            <thead class="bg-surfaceAlt border-b border-borderDark text-[11px] text-inkMuted">
              <tr>
                <th class="py-3 px-4">TIER / PLAN</th>
                <th class="py-3 px-4">RATE LIMIT (BURST / DAILY)</th>
                <th class="py-3 px-4">INCLUDED MODULES</th>
                <th class="py-3 px-4">TENANT ISOLATION</th>
                <th class="py-3 px-4">AUDIT RETENTION</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-borderLight">
              <tr>
                <td class="py-3 px-4 font-bold text-ink">SANDBOX <span class="ml-1 px-1.5 py-0.5 bg-surfaceAlt border border-borderLight text-[10px]">FREE BETA</span></td>
                <td class="py-3 px-4">30 req/min · 1,000 req/day</td>
                <td class="py-3 px-4">MVP 4개 모듈 (Domain, Reliability, Secret, Webhook)</td>
                <td class="py-3 px-4">Logical Row-ID + SSRF Guard</td>
                <td class="py-3 px-4">7 Days</td>
              </tr>
              <tr class="bg-blue-50/50">
                <td class="py-3 px-4 font-bold text-signal">PRO TEAM <span class="ml-1 px-1.5 py-0.5 bg-signal text-white text-[10px]">BETA ACTIVE</span></td>
                <td class="py-3 px-4">120 req/min · 10,000 req/day</td>
                <td class="py-3 px-4">전체 6개 모듈 (+ SentinelOps, Security Policy)</td>
                <td class="py-3 px-4">Strict Row-ID + Custom IP Allowlist</td>
                <td class="py-3 px-4">90 Days</td>
              </tr>
              <tr>
                <td class="py-3 px-4 font-bold text-ink">ENTERPRISE <span class="ml-1 px-1.5 py-0.5 bg-ink text-white text-[10px]">DEDICATED</span></td>
                <td class="py-3 px-4">Custom Token Bucket · SLA 99.95%</td>
                <td class="py-3 px-4">전체 6개 모듈 + 커스텀 탐지 룰셋 엔진</td>
                <td class="py-3 px-4">Dedicated DB Schema + VPC Peering</td>
                <td class="py-3 px-4">365 Days (Immutable)</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>

<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
