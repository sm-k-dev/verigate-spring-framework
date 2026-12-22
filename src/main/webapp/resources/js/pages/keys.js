/*
 * VERIGATE — keys.js  (shared by /portal and /member)
 * API keys are real: they are issued, rotated and revoked by ApiKeyRestController
 * (/portal/api/keys). The raw key is returned exactly once; the server keeps only its SHA-256 hash.
 */
let apiKeys = [];

function loadApiKeys() {
  return VG.api('GET', '/portal/api/keys')
    .then(list => {
      apiKeys = (list || []).map(k => ({ ...k, id: String(k.id) }));
      renderApiKeys();
      renderMemberKeys();
    })
    .catch(err => showToast(`API Key 목록을 불러오지 못했습니다: ${err.message}`, 'error'));
}

/**
 * API Key의 화면 표시 상태를 결정한다.
 * 폐기된 키를 우선 처리하고 만료일이 서버 기준 오늘보다 이전이면 만료로 판단한다.
 * 만료일 당일은 기존 서버 인증 정책에 따라 ACTIVE 상태를 유지한다.
 */
function getApiKeyStatus(item) {
  // 1. 폐기된 API Key는 만료일과 관계없이 REVOKED로 표시한다.
  if (item.status === 'REVOKED') {
    return 'REVOKED';
  }

  // 2. 서버에서 전달받은 오늘 날짜를 가져온다.
  const today = document.body.dataset.serverToday;

  // 3. 만료일이 존재하고 오늘보다 이전이면 EXPIRED로 표시한다.
  if (item.expires && today && item.expires < today) {
    return 'EXPIRED';
  }

  // 4. 만료되지 않은 API Key는 기존 상태를 유지한다.
  return item.status;
}

// API Key의 상태에 따라 색상과 상태 문구를 다르게 표시한다.
function statusCell(item) {
  const status = getApiKeyStatus(item);

  if (status === 'REVOKED') {
    return '<span class="text-crimsonErr font-bold">■ REVOKED</span>';
  }

  if (status === 'EXPIRED') {
    return '<span class="text-amberWarn font-bold">▲ EXPIRED</span>';
  }

  if (status === 'ACTIVE') {
    return '<span class="text-emeraldOp font-bold">● ACTIVE</span>';
  }

  return '<span class="text-inkMuted font-bold">UNKNOWN</span>';
}

function scopeChips(item, extra = '') {
  return item.scopes.map(s => `<span class="px-1.5 py-0.5 bg-surfaceAlt border border-borderLight text-[10px] ${extra}">${escapeHtml(s)}</span>`).join('');
}

function renderApiKeys() {
  const tbody = document.getElementById('api-keys-tbody');
  if (!tbody) return;
  const sandboxSelect = document.getElementById('sandbox-key-select');
  tbody.innerHTML = '';
  if (sandboxSelect) sandboxSelect.innerHTML = '';

  let activeCount = 0;
  apiKeys.forEach(item => {
    //만료일을 반영한 API Key의 표시 상태를 확인한다.
    const status = getApiKeyStatus(item);

    //폐기되거나 만료된 API Key는 활성 키 집계에서 제외한다.
    if (status === 'ACTIVE') activeCount++;

    const isRevoked = status === 'REVOKED';

    if (sandboxSelect) {
      const opt = document.createElement('option');
      opt.value = item.id;
      opt.textContent = `${item.prefix} (${item.name}) [${status}]`;
      sandboxSelect.appendChild(opt);
    }

    const tr = document.createElement('tr');
    tr.className = isRevoked || status === 'EXPIRED' ? 'bg-paper/60 opacity-65' : 'hover:bg-surfaceAlt';
    tr.innerHTML = `
      <td class="py-3 px-3 font-bold text-ink">${escapeHtml(item.name)}</td>
      <td class="py-3 px-3 text-inkMuted">${escapeHtml(item.prefix)}</td>
      <td class="py-3 px-3"><div class="flex flex-wrap gap-1">${scopeChips(item)}</div></td>
      <td class="py-3 px-3 text-inkMuted">${escapeHtml(item.rate)}</td>
      <td class="py-3 px-3">${statusCell(item)}</td>
      <td class="py-3 px-3 text-right">
        ${isRevoked
          ? '<span class="text-[11px] text-inkMuted">폐기됨</span>'
          : `<button onclick="revokeApiKey('${item.id}')" class="px-2.5 py-1 border border-crimsonErr text-crimsonErr hover:bg-crimsonErr hover:text-white text-[11px] font-bold transition-colors cursor-pointer">폐기 (Revoke)</button>`}
      </td>
    `;
    tbody.appendChild(tr);
  });

  const kpi = document.getElementById('kpi-active-keys');
  if (kpi) kpi.textContent = activeCount;
}

function renderMemberKeys() {
  const tbody = document.getElementById('member-keys-tbody');
  if (!tbody) return;
  tbody.innerHTML = apiKeys.map(item => {
    const status = getApiKeyStatus(item);
    // 만료 키도 흐리게 표시하지만 로테이션과 폐기는 계속 허용한다.
    const isRevoked = status === 'REVOKED';
    return `
      <tr class="${isRevoked || status === 'EXPIRED' ? 'bg-paper/60 opacity-65' : ''}">
        <td class="py-3 px-3 font-bold text-ink">${escapeHtml(item.name)}</td>
        <td class="py-3 px-3 text-inkMuted">${escapeHtml(item.prefix)}</td>
        <td class="py-3 px-3">${scopeChips(item, 'mr-1')}</td>
        <td class="py-3 px-3 text-inkMuted">${escapeHtml(item.expires || '-')}</td>
        <td class="py-3 px-3">${statusCell(item)}</td>
        <td class="py-3 px-3 text-right space-x-1">
          ${isRevoked ? '<span class="text-inkMuted">폐기 완료</span>' : `
            <button onclick="rotateApiKey('${item.id}')" class="px-2 py-1 border border-borderDark bg-surface hover:bg-surfaceAlt text-[11px] font-bold cursor-pointer">로테이션</button>
            <button onclick="revokeApiKey('${item.id}')" class="px-2 py-1 border border-crimsonErr text-crimsonErr hover:bg-crimsonErr hover:text-white text-[11px] font-bold cursor-pointer">폐기</button>
          `}
        </td>
      </tr>
    `;
  }).join('');
}

function openNewKeyModal() {
  document.getElementById('input-key-name').value = '';
  document.getElementById('key-modal').classList.remove('hidden');
}

function closeNewKeyModal() {
  document.getElementById('key-modal').classList.add('hidden');
}

/** Show a freshly issued raw key once (portal banner, or toast + clipboard on other pages). */
function showIssuedKey(rawKey) {
  const banner = document.getElementById('new-key-banner');
  if (banner) {
    document.getElementById('generated-raw-key').textContent = rawKey;
    banner.classList.remove('hidden');
  } else {
    copyText(rawKey, `새 API Key(${rawKey.slice(0, 12)}...)`);
  }
}

async function createNewApiKey() {
  const name = document.getElementById('input-key-name').value.trim();
  const env = document.getElementById('input-key-env').value;
  const ratePerMinute = parseInt(document.getElementById('input-key-rate').value, 10) || 60;
  const scopes = Array.from(document.querySelectorAll('.scope-cb:checked')).map(cb => cb.value);

  if (scopes.length === 0) {
    showToast('최소 1개 이상의 모듈 권한 스코프를 선택하세요.', 'error');
    return;
  }
  try {
    const issued = await VG.api('POST', '/portal/api/keys', { name, env, ratePerMinute, scopes });
    closeNewKeyModal();
    await loadApiKeys();
    showIssuedKey(issued.rawKey);
    showToast(`새 API Key (${issued.key.name})가 발급되었습니다.`);
  } catch (e) {
    showToast(`발급 실패: ${e.message}`, 'error');
  }
}

function copyGeneratedKey() {
  copyText(document.getElementById('generated-raw-key').textContent, '발급된 API Key');
}

async function revokeApiKey(id) {
  try {
    const key = await VG.api('POST', `/portal/api/keys/${id}/revoke`);
    await loadApiKeys();
    showToast(`API Key [${key.name}]가 즉시 폐기되었습니다. 이후 호출은 401 KEY_REVOKED로 차단됩니다.`, 'error');
  } catch (e) {
    showToast(`폐기 실패: ${e.message}`, 'error');
  }
}

async function rotateApiKey(id) {
  try {
    const issued = await VG.api('POST', `/portal/api/keys/${id}/rotate`);
    await loadApiKeys();
    showIssuedKey(issued.rawKey);
    showToast(`API Key [${issued.key.name}]가 로테이션되었습니다. 새 키를 복사하세요.`);
  } catch (e) {
    showToast(`로테이션 실패: ${e.message}`, 'error');
  }
}
