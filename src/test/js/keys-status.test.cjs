// 프로젝트 루트에서 실행: node --test src/test/js/keys-status.test.cjs
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

// 포털과 마이페이지에서 사용하는 실제 상태 판단 함수를 불러온다.
const keysPath = path.resolve(__dirname, '../../main/webapp/resources/js/pages/keys.js');
const keysSource = fs.readFileSync(keysPath, 'utf8');

// JSP가 전달하는 서버 날짜를 고정해 실행 시각과 관계없이 같은 경계를 검증한다.
const yesterday = '2026-12-15';
const today = '2026-12-16';
const tomorrow = '2026-12-17';
const context = {
  document: { body: { dataset: { serverToday: today } } }
};
vm.runInNewContext(keysSource, context, { filename: keysPath });
const { getApiKeyStatus } = context;

// 활성 키의 만료일 경계: 어제는 만료, 오늘과 내일은 유효하다.

test('만료일이 어제인 활성 키는 EXPIRED로 표시한다', () => {
  assert.equal(getApiKeyStatus({ status: 'ACTIVE', expires: yesterday }), 'EXPIRED');
});

test('만료일이 오늘인 활성 키는 ACTIVE를 유지한다', () => {
  assert.equal(getApiKeyStatus({ status: 'ACTIVE', expires: today }), 'ACTIVE');
});

test('만료일이 내일인 활성 키는 ACTIVE를 유지한다', () => {
  assert.equal(getApiKeyStatus({ status: 'ACTIVE', expires: tomorrow }), 'ACTIVE');
});

test('만료일이 없는 활성 키는 ACTIVE를 유지한다', () => {
  assert.equal(getApiKeyStatus({ status: 'ACTIVE', expires: null }), 'ACTIVE');
});

// 폐기와 만료가 동시에 해당하는 경우에도 폐기가 우선한다.
test('만료일이 어제인 폐기 키는 REVOKED를 유지한다', () => {
  assert.equal(getApiKeyStatus({ status: 'REVOKED', expires: yesterday }), 'REVOKED');
});

test('만료일이 오늘인 폐기 키는 REVOKED를 유지한다', () => {
  assert.equal(getApiKeyStatus({ status: 'REVOKED', expires: today }), 'REVOKED');
});

test('만료일이 내일인 폐기 키는 REVOKED를 유지한다', () => {
  assert.equal(getApiKeyStatus({ status: 'REVOKED', expires: tomorrow }), 'REVOKED');
});

test('만료일이 없는 폐기 키는 REVOKED를 유지한다', () => {
  assert.equal(getApiKeyStatus({ status: 'REVOKED', expires: null }), 'REVOKED');
});
