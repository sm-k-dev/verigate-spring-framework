/* VERIGATE — 08 status & SLA page script (split from the single-file prototype) */
// -------------------------------------------------------------------------
// 10. PUBLIC STATUS & SLA PAGE + LEGAL / COMPLIANCE VIEWER
// -------------------------------------------------------------------------
const statusModulesData = [
  { name: 'API Gateway & Auth Filter', uptime: '99.998%', latency: '8ms', degradedIndex: -1 },
  { name: '01. Domain Security Inspector', uptime: '99.972%', latency: '142ms', degradedIndex: 31 },
  { name: '02. API Reliability Monitor', uptime: '99.991%', latency: '94ms', degradedIndex: -1 },
  { name: '03. Secret Leak Detector', uptime: '99.995%', latency: '24ms', degradedIndex: -1 },
  { name: '04. Webhook Security Gateway', uptime: '99.999%', latency: '12ms', degradedIndex: -1 },
  { name: '05~06. SentinelOps & Security Policy', uptime: '99.985%', latency: '39ms', degradedIndex: -1 }
];

let statusSubscribers = ['oncall@acme-fintech.kr', 'https://hooks.slack.com/services/T00/B00/VG'];

function renderStatusPage() {
  const list = document.getElementById('status-modules-list');
  if (!list) return;
  list.innerHTML = statusModulesData.map(m => {
    const bars = Array.from({ length: 45 }, (_, i) => {
      const color = i === m.degradedIndex ? 'bg-amberWarn' : 'bg-emeraldOp';
      return `<span class="flex-1 h-5 ${color} inline-block" title="Day -${45 - i}: ${i === m.degradedIndex ? 'Degraded Latency' : '100% Operational'}"></span>`;
    }).join('');
    return `
      <div class="p-3 bg-surfaceAlt border border-borderLight space-y-2">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <span class="font-bold text-ink">${m.name}</span>
          <div class="flex items-center gap-3 text-[11px]">
            <span class="text-inkMuted">AVG RTT: <strong class="text-ink">${m.latency}</strong></span>
            <span class="text-emeraldOp font-bold">${m.uptime} UPTIME</span>
          </div>
        </div>
        <div class="flex gap-[2px]">${bars}</div>
      </div>
    `;
  }).join('');

  renderStatusSubscribers();
}

function renderStatusSubscribers() {
  const box = document.getElementById('status-subscribers-list');
  if (!box) return;
  box.innerHTML = statusSubscribers.map(s => `
    <div class="px-2.5 py-1.5 bg-surface border border-borderLight flex items-center justify-between">
      <span class="truncate">${s}</span>
      <span class="text-emeraldOp font-bold ml-2">SUBSCRIBED</span>
    </div>
  `).join('');
}

function subscribeStatusAlert() {
  const input = document.getElementById('status-sub-input');
  const val = input.value.trim();
  if (!val) {
    showToast('알림을 수신할 이메일 또는 Webhook URL을 입력하세요.', 'error');
    return;
  }
  statusSubscribers.unshift(val);
  input.value = '';
  renderStatusSubscribers();
  showToast(`상태 알림 구독 대상(${val})이 등록되었습니다.`);
}

window.addEventListener('DOMContentLoaded', () => {
  renderStatusPage();
});
