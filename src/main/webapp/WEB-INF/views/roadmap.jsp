<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageId" value="roadmap"/>
<c:set var="pageTitle" value="로드맵"/>
<c:set var="pageScripts" value="roadmap"/>
<%@ include file="/WEB-INF/views/layout/top.jspf" %>

    <section id="view-roadmap" class="space-y-6">
      <div class="bg-surface border border-borderDark p-6 shadow-card flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <span class="font-mono text-xs font-bold text-signal uppercase">07 // ROADMAP &amp; GOVERNANCE</span>
          <h2 class="text-2xl sm:text-3xl font-bold text-ink mt-0.5">16주 4인 병렬 개발 로드맵 &amp; 합의 보드</h2>
        </div>
        <div class="flex flex-wrap gap-1.5 font-mono text-xs">
          <button onclick="filterRoadmap('ALL')" id="rm-filter-ALL" class="rm-filter-btn px-3 py-1.5 bg-ink text-white font-bold cursor-pointer">전체 (A~D)</button>
          <button onclick="filterRoadmap('A')" id="rm-filter-A" class="rm-filter-btn px-3 py-1.5 bg-surfaceAlt text-ink border border-borderLight cursor-pointer">역할 A</button>
          <button onclick="filterRoadmap('B')" id="rm-filter-B" class="rm-filter-btn px-3 py-1.5 bg-surfaceAlt text-ink border border-borderLight cursor-pointer">역할 B</button>
          <button onclick="filterRoadmap('C')" id="rm-filter-C" class="rm-filter-btn px-3 py-1.5 bg-surfaceAlt text-ink border border-borderLight cursor-pointer">역할 C</button>
          <button onclick="filterRoadmap('D')" id="rm-filter-D" class="rm-filter-btn px-3 py-1.5 bg-surfaceAlt text-ink border border-borderLight cursor-pointer">역할 D</button>
        </div>
      </div>

      <div id="roadmap-phases-grid" class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4"></div>

      <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div class="lg:col-span-7 bg-surface border border-borderDark p-5 space-y-4">
          <div class="flex items-center justify-between border-b border-borderLight pb-3">
            <h3 class="text-lg font-bold text-ink">팀 핵심 의사결정 합의 체크리스트</h3>
            <span class="font-mono text-[11px] text-inkMuted">클릭하여 상태 변경</span>
          </div>
          <div id="decisions-list" class="divide-y divide-borderLight font-mono text-xs"></div>
        </div>

        <div class="lg:col-span-5 bg-ink text-white border border-borderDark p-5 space-y-3 shadow-card">
          <div class="font-mono text-xs font-bold text-blue-300">PR MERGE QUALITY GATE</div>
          <h3 class="text-lg font-bold">필수 보안 · 격리 검증 규칙</h3>
          <ul class="space-y-2.5 font-mono text-xs text-slate-200 leading-relaxed">
            <li class="p-2.5 bg-white/5 border border-white/10"><strong class="text-emerald-300">[GATE 01]</strong> 모든 Repository 조회/수정에 <code class="text-blue-200">tenantId</code> 강제</li>
            <li class="p-2.5 bg-white/5 border border-white/10"><strong class="text-emerald-300">[GATE 02]</strong> 사설 IP/메타데이터 대역 SSRF 차단</li>
            <li class="p-2.5 bg-white/5 border border-white/10"><strong class="text-emerald-300">[GATE 03]</strong> 타 모듈 Repository 직접 참조 금지</li>
            <li class="p-2.5 bg-white/5 border border-white/10"><strong class="text-emerald-300">[GATE 04]</strong> 보안 필터·서명 검증 단위 테스트 통과</li>
          </ul>
        </div>
      </div>
    </section>

<%@ include file="/WEB-INF/views/layout/bottom.jspf" %>

<%@ include file="/WEB-INF/views/layout/scripts.jspf" %>
