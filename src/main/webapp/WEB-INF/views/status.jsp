<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="status"/>
<c:set var="pageTitle" value="상태 & SLA"/>
<c:set var="pageScripts" value="status"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-status" class="space-y-6">
      <div class="bg-surface border border-borderDark p-6 shadow-card flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <span class="font-mono text-xs font-bold text-signal uppercase">08 // PUBLIC SYSTEM STATUS &amp; SLA</span>
          <h2 class="text-2xl sm:text-3xl font-bold text-ink mt-0.5">VERIGATE 실시간 게이트웨이 상태 및 가동률</h2>
        </div>
        <div class="px-4 py-3 bg-emerald-50 border border-emeraldOp font-mono text-xs shrink-0">
          <div class="font-bold text-emeraldOp">● ALL SYSTEMS OPERATIONAL</div>
          <div class="text-[11px] text-inkMuted mt-0.5">90D SLA: <strong class="text-ink">99.984%</strong></div>
        </div>
      </div>

      <div class="bg-surface border border-borderDark p-5 space-y-4">
        <div class="font-mono text-xs font-bold text-ink border-b border-borderLight pb-2">6 CORE MODULES UPTIME (LAST 45 DAYS)</div>
        <div id="status-modules-list" class="space-y-4 font-mono text-xs"></div>
      </div>

      <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div class="lg:col-span-7 bg-surface border border-borderDark p-5 space-y-3 font-mono text-xs">
          <div class="font-bold text-ink border-b border-borderLight pb-2">INCIDENT &amp; MAINTENANCE LOG</div>
          <div class="p-3 bg-surfaceAlt border border-borderLight space-y-1">
            <div class="flex justify-between font-bold"><span>2026-11-28 · Domain TLS 검사 지연 (14분)</span><span class="text-emeraldOp">RESOLVED</span></div>
            <p class="font-sans text-xs text-inkMuted">외부 OCSP 응답 지연 해소 및 커넥션 풀 최적화 완료</p>
          </div>
          <div class="p-3 bg-surfaceAlt border border-borderLight space-y-1">
            <div class="flex justify-between font-bold"><span>2026-11-12 · Redis Rate-Limit 무중단 점검</span><span class="text-signal">MAINTENANCE</span></div>
            <p class="font-sans text-xs text-inkMuted">무중단 페일오버 검증 완료</p>
          </div>
        </div>

        <div class="lg:col-span-5 bg-surface border border-borderDark p-5 space-y-3 font-mono text-xs">
          <div class="font-bold text-ink border-b border-borderLight pb-2">INCIDENT ALERT SUBSCRIPTION</div>
          <div class="flex gap-2">
            <input id="status-sub-input" type="text" placeholder="oncall@acme-fintech.kr 또는 Webhook URL" class="flex-1 px-3 py-2 bg-surfaceAlt border border-borderLight text-ink" />
            <button onclick="subscribeStatusAlert()" class="px-4 py-2 bg-signal text-white font-bold cursor-pointer">구독</button>
          </div>
          <div id="status-subscribers-list" class="space-y-1.5 pt-2 text-[11px]"></div>
        </div>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>

<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
