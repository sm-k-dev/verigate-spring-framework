<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="portal"/>
<c:set var="pageTitle" value="개발자 포털"/>
<c:set var="pageScripts" value="keys,portal"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-portal">
      <div class="bg-surface border border-borderDark shadow-editorial overflow-hidden">
        <div class="px-4 sm:px-6 py-3.5 bg-surfaceAlt border-b border-borderDark flex flex-wrap items-center justify-between gap-2 font-mono text-xs">
          <div class="flex items-center gap-2">
            <span class="px-2.5 py-0.5 bg-signal text-white font-bold">DEVELOPER PORTAL</span>
            <span class="text-inkMuted">ORG: <strong id="portal-org-name" class="text-ink">acme-fintech-kr</strong> (<code id="portal-tenant-id" class="text-signal">ten_9f8a2c4e</code>)</span>
          </div>
          <div class="flex items-center gap-3">
            <span id="portal-tier-label" class="hidden md:inline text-inkMuted">TIER: PRO TEAM (300,000 req/mo)</span>
            <button onclick="switchMainView('member')" class="px-2.5 py-1 bg-surface hover:bg-ink hover:text-white text-ink border border-borderDark text-[11px] font-bold cursor-pointer transition-colors">회원·결제 관리 →</button>
          </div>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-12 min-h-[660px]">
          <aside class="md:col-span-3 lg:col-span-2 bg-paper border-b md:border-b-0 md:border-r border-borderLight p-3 flex md:flex-col justify-between gap-3">
            <div class="flex md:flex-col gap-1 overflow-x-auto w-full font-mono text-xs">
              <button onclick="switchPortalTab('overview')" id="ptab-overview" class="portal-nav-btn bg-ink text-white px-3 py-2 text-left font-bold whitespace-nowrap cursor-pointer">01. 대시보드 &amp; 사용량</button>
              <button onclick="switchPortalTab('reports')" id="ptab-reports" class="portal-nav-btn bg-surface text-inkMuted hover:text-ink px-3 py-2 text-left font-semibold border border-borderLight whitespace-nowrap cursor-pointer">02. 모듈 검사 리포트</button>
              <button onclick="switchPortalTab('keys')" id="ptab-keys" class="portal-nav-btn bg-surface text-inkMuted hover:text-ink px-3 py-2 text-left font-semibold border border-borderLight whitespace-nowrap cursor-pointer">03. API Key 관리</button>
              <button onclick="switchPortalTab('docs')" id="ptab-docs" class="portal-nav-btn bg-surface text-inkMuted hover:text-ink px-3 py-2 text-left font-semibold border border-borderLight whitespace-nowrap cursor-pointer">04. OpenAPI 문서</button>
              <button onclick="switchPortalTab('sandbox')" id="ptab-sandbox" class="portal-nav-btn bg-surface text-inkMuted hover:text-ink px-3 py-2 text-left font-semibold border border-borderLight whitespace-nowrap cursor-pointer">05. 라이브 샌드박스</button>
              <button onclick="switchPortalTab('settings')" id="ptab-settings" class="portal-nav-btn bg-surface text-inkMuted hover:text-ink px-3 py-2 text-left font-semibold border border-borderLight whitespace-nowrap cursor-pointer">06. 테넌트 격리 설정</button>
            </div>

            <div class="hidden md:block border-t border-borderLight pt-3 font-mono text-[11px] text-inkMuted space-y-1.5">
              <div class="font-bold text-ink">QUOTA METER</div>
              <div>분당 제한: 120 req/m</div>
              <div>잔여 쿼터: <span class="text-emeraldOp font-bold">8,412</span> / 10,000</div>
              <div class="w-full h-2 bg-surface border border-borderLight mt-1">
                <div class="h-full bg-emeraldOp" style="width: 84.1%"></div>
              </div>
            </div>
          </aside>

          <div class="md:col-span-9 lg:col-span-10 p-5 sm:p-7 bg-surface overflow-x-hidden">
            <!-- 3-1 Overview -->
            <div id="portal-overview" class="space-y-6">
              <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-borderLight pb-4">
                <div>
                  <h3 class="text-xl font-bold text-ink">테넌트 API 텔레메트리 및 사용량 현황</h3>
                  <p class="text-xs text-inkMuted mt-0.5">기간별 호출 추이, 게이트웨이 지연시간, 보안 차단 로그를 확인합니다.</p>
                </div>
                <div class="flex items-center border border-borderDark bg-surfaceAlt divide-x divide-borderLight font-mono text-xs self-start">
                  <button onclick="setTelemetryRange('24H')" id="range-24H" class="px-3 py-1.5 bg-ink text-white font-bold cursor-pointer">24H</button>
                  <button onclick="setTelemetryRange('7D')" id="range-7D" class="px-3 py-1.5 text-ink hover:bg-white cursor-pointer">7D</button>
                  <button onclick="setTelemetryRange('30D')" id="range-30D" class="px-3 py-1.5 text-ink hover:bg-white cursor-pointer">30D</button>
                </div>
              </div>

              <div class="grid grid-cols-2 lg:grid-cols-4 gap-3">
                <div class="p-4 bg-surfaceAlt border border-borderLight">
                  <div class="font-mono text-[11px] text-inkMuted">TOTAL API CALLS</div>
                  <div id="kpi-total-calls" class="text-2xl font-bold text-ink mt-1">1,588</div>
                  <div id="kpi-calls-delta" class="font-mono text-[11px] text-emeraldOp mt-1">▲ +14.2% vs 어제</div>
                </div>
                <div class="p-4 bg-surfaceAlt border border-borderLight">
                  <div class="font-mono text-[11px] text-inkMuted">P95 GATEWAY LATENCY</div>
                  <div id="kpi-latency" class="text-2xl font-bold text-ink mt-1">34ms</div>
                  <div class="font-mono text-[11px] text-inkMuted mt-1">SLA 목표: &lt; 100ms</div>
                </div>
                <div class="p-4 bg-surfaceAlt border border-borderLight">
                  <div class="font-mono text-[11px] text-inkMuted">BLOCKED THREATS / SSRF</div>
                  <div id="kpi-blocked" class="text-2xl font-bold text-crimsonErr mt-1">3</div>
                  <div class="font-mono text-[11px] text-inkMuted mt-1">SSRF · Replay · 401</div>
                </div>
                <div class="p-4 bg-surfaceAlt border border-borderLight">
                  <div class="font-mono text-[11px] text-inkMuted">ACTIVE API KEYS</div>
                  <div id="kpi-active-keys" class="text-2xl font-bold text-signal mt-1">2</div>
                  <div class="font-mono text-[11px] text-emeraldOp mt-1">최소 권한 적용됨</div>
                </div>
              </div>

              <div class="grid grid-cols-1 lg:grid-cols-12 gap-4">
                <div class="lg:col-span-7 border border-borderLight p-4 bg-surfaceAlt">
                  <div class="flex items-center justify-between mb-3 font-mono text-xs">
                    <span class="font-bold text-ink">TRAFFIC &amp; BLOCKED REQUEST TREND</span>
                    <div class="flex items-center gap-3 text-[10px]">
                      <span class="flex items-center gap-1"><span class="w-2.5 h-2.5 bg-signal inline-block"></span> 성공 (2xx)</span>
                      <span class="flex items-center gap-1"><span class="w-2.5 h-2.5 bg-crimsonErr inline-block"></span> 차단 (4xx)</span>
                    </div>
                  </div>
                  <div class="bg-surface border border-borderLight p-3">
                    <svg id="traffic-svg-chart" viewBox="0 0 500 150" class="w-full h-36 overflow-visible">
                      <line x1="0" y1="30" x2="500" y2="30" stroke="#E2E8F0" stroke-dasharray="3 3"/>
                      <line x1="0" y1="75" x2="500" y2="75" stroke="#E2E8F0" stroke-dasharray="3 3"/>
                      <line x1="0" y1="120" x2="500" y2="120" stroke="#0B192C" stroke-width="1"/>
                      <polyline id="traffic-polyline" fill="none" stroke="#1D4ED8" stroke-width="2.5" points="0,105 70,92 140,98 210,65 280,72 350,42 420,48 500,25"/>
                      <polyline id="error-polyline" fill="none" stroke="#E11D48" stroke-width="2" points="0,118 70,118 140,112 210,118 280,115 350,118 420,108 500,116"/>
                    </svg>
                    <div class="flex justify-between font-mono text-[10px] text-inkMuted mt-1">
                      <span>T-7</span><span>T-6</span><span>T-5</span><span>T-4</span><span>T-3</span><span>T-2</span><span>T-1</span><span>NOW</span>
                    </div>
                  </div>
                </div>

                <div class="lg:col-span-5 border border-borderLight p-4 bg-surfaceAlt space-y-3 font-mono text-xs">
                  <div class="flex items-center justify-between">
                    <span class="font-bold text-ink">MODULE BREAKDOWN</span>
                    <span class="text-[10px] text-inkMuted">SHARE %</span>
                  </div>
                  <div class="space-y-2.5">
                    <div>
                      <div class="flex justify-between mb-1"><span>Domain Security</span><span class="font-bold">40.4%</span></div>
                      <div class="w-full h-2.5 bg-surface border border-borderLight"><div class="h-full bg-signal" style="width: 40.4%"></div></div>
                    </div>
                    <div>
                      <div class="flex justify-between mb-1"><span>Webhook Security</span><span class="font-bold">30.5%</span></div>
                      <div class="w-full h-2.5 bg-surface border border-borderLight"><div class="h-full bg-ink" style="width: 30.5%"></div></div>
                    </div>
                    <div>
                      <div class="flex justify-between mb-1"><span>Secret Detector</span><span class="font-bold">18.3%</span></div>
                      <div class="w-full h-2.5 bg-surface border border-borderLight"><div class="h-full bg-emeraldOp" style="width: 18.3%"></div></div>
                    </div>
                    <div>
                      <div class="flex justify-between mb-1"><span>Reliability + SentinelOps</span><span class="font-bold">10.8%</span></div>
                      <div class="w-full h-2.5 bg-surface border border-borderLight"><div class="h-full bg-amberWarn" style="width: 10.8%"></div></div>
                    </div>
                  </div>
                </div>
              </div>

              <div class="border border-borderLight">
                <div class="px-4 py-3 bg-surfaceAlt border-b border-borderLight flex flex-col sm:flex-row sm:items-center justify-between gap-2 font-mono text-xs">
                  <span class="font-bold text-ink">LIVE SECURITY &amp; AUDIT STREAM</span>
                  <div class="flex flex-wrap items-center gap-2">
                    <input id="audit-search-input" oninput="filterAuditLogs()" type="text" placeholder="엔드포인트/키 검색..." class="px-2.5 py-1 bg-surface border border-borderLight text-xs focus:outline-none focus:border-signal" />
                    <select id="audit-status-filter" onchange="filterAuditLogs()" class="px-2 py-1 bg-surface border border-borderLight text-xs focus:outline-none">
                      <option value="ALL">ALL STATUS</option>
                      <option value="200">200 OK</option>
                      <option value="BLOCKED">401/403/422 BLOCKED</option>
                    </select>
                  </div>
                </div>
                <div class="overflow-x-auto">
                  <table class="w-full text-left font-mono text-xs">
                    <thead class="bg-paper border-b border-borderLight text-[11px] text-inkMuted">
                      <tr>
                        <th class="py-2 px-3">TIME</th>
                        <th class="py-2 px-3">ENDPOINT</th>
                        <th class="py-2 px-3">KEY PREFIX</th>
                        <th class="py-2 px-3">VERDICT</th>
                        <th class="py-2 px-3">LATENCY</th>
                      </tr>
                    </thead>
                    <tbody id="audit-log-tbody" class="divide-y divide-borderLight"></tbody>
                  </table>
                </div>
              </div>
            </div>

            <!-- 3-2 Reports -->
            <div id="portal-reports" class="hidden space-y-6">
              <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-borderLight pb-4">
                <div>
                  <h3 class="text-xl font-bold text-ink">모듈별 상세 보안 검사 리포트</h3>
                  <p class="text-xs text-inkMuted mt-0.5">도메인 TLS/DNS, 엔드포인트 가용성, SentinelOps 이상 탐지 리포트입니다.</p>
                </div>
                <div class="flex border border-borderDark bg-surfaceAlt divide-x divide-borderLight font-mono text-xs self-start">
                  <button onclick="switchReportTab('domain')" id="rep-tab-domain" class="px-3 py-1.5 bg-ink text-white font-bold cursor-pointer">Domain TLS/DNS</button>
                  <button onclick="switchReportTab('reliability')" id="rep-tab-reliability" class="px-3 py-1.5 text-ink hover:bg-white cursor-pointer">API Reliability</button>
                  <button onclick="switchReportTab('sentinel')" id="rep-tab-sentinel" class="px-3 py-1.5 text-ink hover:bg-white cursor-pointer">SentinelOps 인시던트</button>
                </div>
              </div>

              <div id="report-panel-domain" class="space-y-4">
                <div class="p-4 bg-surfaceAlt border border-borderLight flex flex-col sm:flex-row sm:items-center justify-between gap-3 font-mono text-xs">
                  <div class="flex items-center gap-3">
                    <span class="font-bold">TARGET DOMAIN:</span>
                    <select id="domain-report-select" onchange="renderDomainReport()" class="px-3 py-1.5 bg-surface border border-borderLight font-bold">
                      <option value="acme">checkout.acme-pay.kr (Grade A)</option>
                      <option value="staging">staging-api.verigate.io (Grade B · 만료 임박)</option>
                    </select>
                  </div>
                  <span class="text-inkMuted">LAST INSPECTED: 2026-12-07 15:10 KST</span>
                </div>
                <div class="grid grid-cols-1 md:grid-cols-3 gap-4" id="domain-report-cards"></div>
                <div class="border border-borderLight">
                  <div class="px-4 py-2.5 bg-surfaceAlt border-b border-borderLight font-mono text-xs font-bold">HTTP SECURITY HEADERS &amp; DNS RECORD AUDIT</div>
                  <div id="domain-headers-list" class="divide-y divide-borderLight font-mono text-xs"></div>
                </div>
              </div>

              <div id="report-panel-reliability" class="hidden space-y-4">
                <div class="grid grid-cols-1 sm:grid-cols-3 gap-3 font-mono text-xs">
                  <div class="p-4 bg-surfaceAlt border border-borderLight">
                    <div class="text-[11px] text-inkMuted">30D COMPOSITE UPTIME</div>
                    <div class="text-2xl font-bold text-emeraldOp mt-1">99.982%</div>
                    <div class="text-[11px] text-inkMuted mt-1">Downtime: 7m 42s</div>
                  </div>
                  <div class="p-4 bg-surfaceAlt border border-borderLight">
                    <div class="text-[11px] text-inkMuted">GLOBAL AVG TTFB</div>
                    <div class="text-2xl font-bold text-ink mt-1">118ms</div>
                    <div class="text-[11px] text-inkMuted mt-1">Seoul · Tokyo · Frankfurt</div>
                  </div>
                  <div class="p-4 bg-surfaceAlt border border-borderLight">
                    <div class="text-[11px] text-inkMuted">MONITORED TARGETS</div>
                    <div class="text-2xl font-bold text-ink mt-1">4 Endpoints</div>
                    <div class="text-[11px] text-emeraldOp mt-1">All Returning 200 OK</div>
                  </div>
                </div>
                <div class="border border-borderLight overflow-x-auto">
                  <table class="w-full text-left font-mono text-xs">
                    <thead class="bg-surfaceAlt border-b border-borderLight text-[11px] text-inkMuted">
                      <tr>
                        <th class="py-2.5 px-3">ENDPOINT URL</th>
                        <th class="py-2.5 px-3">INTERVAL</th>
                        <th class="py-2.5 px-3">STATUS</th>
                        <th class="py-2.5 px-3">AVG LATENCY</th>
                        <th class="py-2.5 px-3">UPTIME (7D)</th>
                      </tr>
                    </thead>
                    <tbody class="divide-y divide-borderLight">
                      <tr>
                        <td class="py-2.5 px-3 font-bold">https://api.acme-pay.kr/health</td>
                        <td class="py-2.5 px-3">1 min</td>
                        <td class="py-2.5 px-3 text-emeraldOp font-bold">● 200 UP</td>
                        <td class="py-2.5 px-3">48ms</td>
                        <td class="py-2.5 px-3">100.0%</td>
                      </tr>
                      <tr>
                        <td class="py-2.5 px-3 font-bold">https://auth.acme-pay.kr/oauth/token</td>
                        <td class="py-2.5 px-3">1 min</td>
                        <td class="py-2.5 px-3 text-emeraldOp font-bold">● 200 UP</td>
                        <td class="py-2.5 px-3">94ms</td>
                        <td class="py-2.5 px-3">99.96%</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>

              <div id="report-panel-sentinel" class="hidden space-y-4">
                <div id="sentinel-incidents-list" class="space-y-3"></div>
              </div>
            </div>

            <!-- 3-3 API Keys -->
            <div id="portal-keys" class="hidden space-y-6">
              <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-borderLight pb-4">
                <div>
                  <h3 class="text-xl font-bold text-ink">API Key 발급 및 모듈 스코프 제어</h3>
                  <p class="text-xs text-inkMuted mt-0.5">발급 직후 1회만 원문이 표시되며 폐기된 키는 샌드박스에서도 즉시 차단됩니다.</p>
                </div>
                <button onclick="openNewKeyModal()" class="px-4 py-2 bg-signal hover:bg-signalHover text-white font-mono text-xs font-semibold cursor-pointer shrink-0">
                  + 새 API Key 발급
                </button>
              </div>

              <div id="new-key-banner" class="hidden border border-signal bg-blue-50 p-4 space-y-2 font-mono text-xs">
                <div class="flex items-center justify-between">
                  <span class="font-bold text-signal">NEW API KEY ISSUED — 지금 복사해 두세요</span>
                  <button onclick="document.getElementById('new-key-banner').classList.add('hidden')" class="text-inkMuted underline cursor-pointer">닫기</button>
                </div>
                <div class="flex items-center gap-2">
                  <code id="generated-raw-key" class="flex-1 p-2.5 bg-ink text-blue-200 select-all overflow-x-auto"></code>
                  <button onclick="copyGeneratedKey()" class="px-3 py-2.5 bg-surface border border-borderDark font-bold hover:bg-surfaceAlt cursor-pointer shrink-0">복사하기</button>
                </div>
              </div>

              <div class="border border-borderLight overflow-x-auto">
                <table class="w-full text-left font-mono text-xs">
                  <thead class="bg-surfaceAlt border-b border-borderLight text-[11px] text-inkMuted">
                    <tr>
                      <th class="py-2.5 px-3">KEY NAME</th>
                      <th class="py-2.5 px-3">PREFIX</th>
                      <th class="py-2.5 px-3">ALLOWED SCOPES</th>
                      <th class="py-2.5 px-3">RATE LIMIT</th>
                      <th class="py-2.5 px-3">STATUS</th>
                      <th class="py-2.5 px-3 text-right">ACTION</th>
                    </tr>
                  </thead>
                  <tbody id="api-keys-tbody" class="divide-y divide-borderLight"></tbody>
                </table>
              </div>
            </div>

            <!-- 3-4 OpenAPI Docs -->
            <div id="portal-docs" class="hidden space-y-5">
              <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2 border-b border-borderLight pb-4">
                <div>
                  <h3 class="text-xl font-bold text-ink">OpenAPI 3.1 레퍼런스 &amp; 표준 에러 규약</h3>
                  <p class="text-xs text-inkMuted mt-0.5">6대 모듈의 요청 스키마와 cURL / Java 21 / TypeScript 예제를 제공합니다.</p>
                </div>
                <span class="font-mono text-xs px-2.5 py-1 bg-surfaceAlt border border-borderLight">BASE URL: <strong>https://api.verigate.io/v1</strong></span>
              </div>

              <div class="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
                <div class="lg:col-span-3 border border-borderLight bg-surfaceAlt divide-y divide-borderLight font-mono text-xs">
                  <button onclick="selectDocEndpoint('domain')" id="doc-btn-domain" class="doc-nav-btn w-full p-3 text-left bg-ink text-white font-bold cursor-pointer">POST /domain/inspect</button>
                  <button onclick="selectDocEndpoint('reliability')" id="doc-btn-reliability" class="doc-nav-btn w-full p-3 text-left hover:bg-white cursor-pointer">POST /reliability/probe</button>
                  <button onclick="selectDocEndpoint('secret')" id="doc-btn-secret" class="doc-nav-btn w-full p-3 text-left hover:bg-white cursor-pointer">POST /secret/scan</button>
                  <button onclick="selectDocEndpoint('webhook')" id="doc-btn-webhook" class="doc-nav-btn w-full p-3 text-left hover:bg-white cursor-pointer">POST /webhook/verify</button>
                  <button onclick="selectDocEndpoint('sentinel')" id="doc-btn-sentinel" class="doc-nav-btn w-full p-3 text-left hover:bg-white cursor-pointer">POST /sentinel/events</button>
                  <button onclick="selectDocEndpoint('security')" id="doc-btn-security" class="doc-nav-btn w-full p-3 text-left hover:bg-white cursor-pointer">POST /security/evaluate</button>
                </div>

                <div class="lg:col-span-4 border border-borderLight p-4 space-y-4">
                  <div>
                    <span id="doc-scope-badge" class="font-mono text-[10px] px-2 py-0.5 bg-signal text-white font-bold">SCOPE: domain:inspect</span>
                    <h4 id="doc-title" class="text-lg font-bold text-ink mt-1.5">도메인 TLS/DNS 보안 진단</h4>
                    <p id="doc-desc" class="text-xs text-inkMuted mt-1 leading-relaxed"></p>
                  </div>
                  <div class="border-t border-borderLight pt-3">
                    <div class="font-mono text-[11px] font-bold uppercase text-ink mb-2">REQUEST PARAMETERS</div>
                    <div id="doc-params-list" class="space-y-2 font-mono text-xs"></div>
                  </div>
                </div>

                <div class="lg:col-span-5 border border-borderDark bg-ink text-white flex flex-col">
                  <div class="flex items-center justify-between px-3 py-2 bg-white/5 border-b border-white/10 font-mono text-[11px]">
                    <div class="flex gap-1">
                      <button onclick="setDocLang('curl')" id="doc-lang-curl" class="px-2 py-0.5 bg-signal text-white cursor-pointer">cURL</button>
                      <button onclick="setDocLang('java')" id="doc-lang-java" class="px-2 py-0.5 bg-white/10 text-slate-300 hover:text-white cursor-pointer">Java 21</button>
                      <button onclick="setDocLang('ts')" id="doc-lang-ts" class="px-2 py-0.5 bg-white/10 text-slate-300 hover:text-white cursor-pointer">TypeScript</button>
                    </div>
                    <button onclick="copyDocSnippet()" class="text-blue-300 hover:underline cursor-pointer">COPY</button>
                  </div>
                  <pre id="doc-code-snippet" class="p-3.5 font-mono text-xs text-emerald-300 overflow-x-auto leading-relaxed whitespace-pre-wrap"></pre>
                </div>
              </div>
            </div>

            <!-- 3-5 Sandbox -->
            <div id="portal-sandbox" class="hidden space-y-5">
              <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2 border-b border-borderLight pb-4">
                <div>
                  <h3 class="text-xl font-bold text-ink">라이브 OpenAPI 샌드박스</h3>
                  <p class="text-xs text-inkMuted mt-0.5">발급된 API Key의 활성/폐기 상태, 권한 스코프, SSRF 차단을 검증합니다.</p>
                </div>
                <div class="flex items-center gap-2 font-mono text-xs">
                  <span class="text-inkMuted">X-API-Key:</span>
                  <select id="sandbox-key-select" class="px-2.5 py-1 bg-surfaceAlt border border-borderLight font-bold text-ink focus:outline-none"></select>
                </div>
              </div>

              <div class="flex flex-col sm:flex-row gap-2">
                <select id="sandbox-endpoint-select" onchange="loadSandboxPreset()" class="flex-1 px-3 py-2.5 bg-surfaceAlt border border-borderLight font-mono text-xs font-semibold text-ink focus:outline-none">
                  <option value="domain">POST /v1/domain/inspect — 도메인 TLS/DNS 보안 진단</option>
                  <option value="reliability">POST /v1/reliability/probe — 엔드포인트 가용성·지연 체크</option>
                  <option value="secret">POST /v1/secret/scan — 코드/로그 민감정보 유출 탐지</option>
                  <option value="webhook">POST /v1/webhook/verify — 웹훅 HMAC 서명 및 Replay 방어</option>
                  <option value="sentinel">POST /v1/sentinel/events — SentinelOps 보안 이벤트 탐지</option>
                  <option value="security">POST /v1/security/evaluate — 보안 정책 준수 여부 평가</option>
                </select>
                <button onclick="executeSandboxRequest()" class="px-5 py-2.5 bg-signal hover:bg-signalHover text-white font-mono text-xs font-bold uppercase cursor-pointer shrink-0">
                  ▶ Execute Request
                </button>
              </div>

              <div class="grid grid-cols-1 lg:grid-cols-2 gap-4">
                <div class="border border-borderLight flex flex-col">
                  <div class="px-3 py-2 bg-surfaceAlt border-b border-borderLight font-mono text-[11px] font-bold flex justify-between">
                    <span>REQUEST PAYLOAD (JSON)</span>
                    <span class="text-inkMuted">169.254.x / localhost 입력 시 SSRF 422</span>
                  </div>
                  <textarea id="sandbox-req-body" rows="11" class="w-full p-3 bg-surface font-mono text-xs text-ink focus:outline-none resize-none leading-relaxed"></textarea>
                </div>

                <div class="border border-borderDark flex flex-col bg-ink text-white">
                  <div class="px-3 py-2 bg-white/5 border-b border-white/10 font-mono text-[11px] flex justify-between items-center">
                    <span>HTTP RESPONSE</span>
                    <span id="sandbox-status-badge" class="text-emerald-400 font-bold">READY (200 OK · 31ms)</span>
                  </div>
                  <div id="sandbox-res-headers" class="px-3 py-2 bg-white/5 border-b border-white/10 font-mono text-[10px] text-slate-300">
                    X-Tenant-Id: ten_9f8a2c4e · X-RateLimit-Remaining: 119
                  </div>
                  <pre id="sandbox-res-body" class="p-3 font-mono text-xs text-emerald-300 overflow-x-auto leading-relaxed flex-1 whitespace-pre-wrap"></pre>
                </div>
              </div>
            </div>

            <!-- 3-6 Tenant Settings -->
            <div id="portal-settings" class="hidden space-y-6">
              <div class="border-b border-borderLight pb-4">
                <h3 class="text-xl font-bold text-ink">테넌트 격리 · IP 허용목록 · 웹훅 시크릿 설정</h3>
                <p class="text-xs text-inkMuted mt-0.5">조직 단위의 데이터 격리 식별자, 접근 통제 IP 대역 및 서명 검증 시크릿을 관리합니다.</p>
              </div>
              <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 font-mono text-xs">
                <div class="border border-borderLight p-4 bg-surfaceAlt space-y-4">
                  <div class="font-bold text-ink border-b border-borderLight pb-2">TENANT ISOLATION PROFILE</div>
                  <div>
                    <label class="text-[11px] text-inkMuted block mb-1">TENANT IDENTIFIER (IMMUTABLE)</label>
                    <div class="flex gap-2">
                      <input type="text" readonly value="ten_9f8a2c4e" class="flex-1 px-3 py-2 bg-surface border border-borderLight font-bold text-ink" />
                      <button onclick="copyText('ten_9f8a2c4e', 'Tenant ID')" class="px-3 py-2 bg-surface border border-borderDark font-bold cursor-pointer">복사</button>
                    </div>
                  </div>
                  <div>
                    <label class="text-[11px] text-inkMuted block mb-1">WEBHOOK HMAC SIGNING SECRET</label>
                    <div class="flex gap-2">
                      <input id="webhook-secret-input" type="text" readonly value="whsec_live_7b94e102a8f34c91d2" class="flex-1 px-3 py-2 bg-surface border border-borderLight text-ink" />
                      <button onclick="rotateWebhookSecret()" class="px-3 py-2 bg-ink text-white hover:bg-signal font-bold cursor-pointer">키 재발급</button>
                    </div>
                  </div>
                </div>

                <div class="border border-borderLight p-4 bg-surfaceAlt space-y-4">
                  <div class="font-bold text-ink border-b border-borderLight pb-2">API GATEWAY IP ALLOWLIST (CIDR)</div>
                  <div class="flex gap-2">
                    <input id="cidr-input" type="text" placeholder="예: 203.0.113.0/24" class="flex-1 px-3 py-2 bg-surface border border-borderLight text-ink focus:outline-none" />
                    <button onclick="addCidrRule()" class="px-3 py-2 bg-signal text-white font-bold cursor-pointer">추가</button>
                  </div>
                  <div id="cidr-list" class="space-y-1.5"></div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>
<%@ include file="/WEB-INF/views/fragments/key-modal.jspf" %>
<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
