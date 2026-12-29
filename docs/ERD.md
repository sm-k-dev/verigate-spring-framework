# VERIGATE 데이터베이스 설계 (ERD)

- 스키마 파일: `src/main/resources/db/schema.sql`
- DB: 지금은 H2 메모리 DB (PostgreSQL 호환 모드), 운영은 PostgreSQL 전제

**읽는 법**: 그림에는 테이블 이름과 연결 관계, 키(PK·FK·UK)만 있습니다. 컬럼 설명은 그림 아래 표에 있습니다.

| 표시 | 뜻 |
|---|---|
| **PK** | 기본 키 (행 하나를 가리키는 값) |
| **FK** | 다른 테이블을 가리키는 값 |
| **UK** | 중복 불가 |
| `A ──< B` | A 하나에 B 여러 개 (예: 조직 하나에 사용자 여러 명) |
| 점선 | 값은 있지만 FK 제약은 일부러 걸지 않음 |

---

## 한눈에 보기

파란색 테이블은 지금 구현돼 있고, 점선 테이블은 데모 화면을 실제 기능으로 옮길 때 추가할 **설계안**입니다.

```mermaid
flowchart LR
    subgraph STATUS["공개 상태 페이지 (예정)"]
        direction TB
        status_component["status_component<br/>구성 요소"]
        status_daily["status_daily<br/>일별 가동률"]
        status_subscriber["status_subscriber<br/>알림 구독자"]
    end
    subgraph SEC["보안 모듈·운영 (예정)"]
        direction TB
        ip_allowlist["ip_allowlist<br/>허용 IP"]
        domain_report["domain_report<br/>도메인 검사 결과"]
        detection_rule["detection_rule<br/>탐지 규칙"]
        incident["incident<br/>보안 사건"]
    end
    subgraph BILL["결제·사용량 (예정)"]
        direction TB
        subscription["subscription<br/>구독"]
        invoice["invoice<br/>청구서"]
        api_call_log["api_call_log<br/>API 호출 기록"]
        usage_daily["usage_daily<br/>일별 사용량"]
    end
    subgraph TEAM["계정·팀 (예정)"]
        direction TB
        plan["plan<br/>요금제"]
        team_invitation["team_invitation<br/>팀 초대"]
        account_mfa["account_mfa<br/>2단계 인증"]
    end
    subgraph NOW["현재 구현됨"]
        direction TB
        tenant["tenant<br/>조직"]
        account["account<br/>사용자"]
        api_key["api_key<br/>API 키"]
        audit_log["audit_log<br/>감사 기록"]
    end
    classDef now fill:#1D4ED8,stroke:#0B192C,color:#fff,font-weight:bold
    classDef todo fill:#fff,stroke:#0B192C,stroke-dasharray:4 3,color:#0B192C
    class tenant,account,api_key,audit_log now
    class plan,team_invitation,account_mfa,subscription,invoice,api_call_log,usage_daily,ip_allowlist,domain_report,detection_rule,incident,status_component,status_daily,status_subscriber todo
```

| 영역 | 테이블 | 상태 | 지금 이 데이터가 있는 곳 |
|---|---|---|---|
| 현재 | `tenant` 조직, `account` 사용자, `api_key` API 키, `audit_log` 감사 기록, `detection_rule` 탐지 규칙, `incident` 보안 사건 | **구현됨** | DB |
| 계정·팀 | `plan` 요금제, `team_invitation` 팀 초대, `account_mfa` 2단계 인증 | 예정 | `member.js`의 `teamMembers`, `billingPlans` |
| 결제·사용량 | `subscription` 구독, `invoice` 청구서, `api_call_log` API 호출 기록, `usage_daily` 일별 사용량 | 예정 | `member.js`의 `billingInvoices`, `portal.js`의 `auditLogs`, `telemetrySnapshots` |
| 보안 모듈·운영 | `ip_allowlist` 허용 IP, `domain_report` 도메인 검사 결과 | 예정 | `portal.js`의 `allowedCidrs`, `domainReportsData` |
| 공개 상태 페이지 | `status_component` 구성 요소, `status_daily` 일별 가동률, `status_subscriber` 알림 구독자 | 예정 | `status.js` |

---

## 1. 현재 구현된 테이블

```mermaid
erDiagram
    tenant ||--o{ account : ""
    tenant ||--o{ api_key : ""
    tenant |o..o{ audit_log : ""

    tenant["tenant (조직)"] {
        varchar id PK
        varchar org_name UK
    }
    account["account (사용자)"] {
        bigint id PK
        varchar tenant_id FK
        varchar email UK
    }
    api_key["api_key (API 키)"] {
        bigint id PK
        varchar tenant_id FK
        char key_hash UK
    }
    audit_log["audit_log (감사 기록)"] {
        bigint id PK
        varchar tenant_id
    }
```

조직(`tenant`) 하나에 사용자(`account`)와 API 키(`api_key`)가 여러 개 붙습니다. 감사 기록(`audit_log`)은 조직 ID를 갖지만 FK는 걸지 않았습니다 (아래 설명).

### tenant — 조직

고객 회사 하나가 한 행입니다. 모든 고객 데이터를 나누는 기준입니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | VARCHAR(32) | PK | `ten_` + 랜덤 16진수 (예: `ten_9f8a2c4e`). 순번이 아니라서 다른 조직 수를 추측할 수 없음 |
| `org_name` | VARCHAR(100) | UK | 조직 이름 (예: `acme-fintech-kr`) |
| `plan` | VARCHAR(20) | | `FREE` / `STARTER` / `PRO` / `ENTERPRISE` |
| `status` | VARCHAR(20) | | `ACTIVE` / `SUSPENDED`. 정지되면 그 조직의 로그인과 API 키가 모두 막힘 |
| `created_at` | TIMESTAMP | | 가입 시각 |

### account — 사용자

웹 콘솔에 로그인하는 사람입니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | 자동 증가 |
| `tenant_id` | VARCHAR(32) | FK → tenant | 소속 조직 |
| `email` | VARCHAR(200) | UK | 로그인 ID |
| `password_hash` | VARCHAR(100) | | BCrypt 해시 (원문 저장 안 함) |
| `display_name` | VARCHAR(100) | | 화면에 보이는 이름 |
| `title` | VARCHAR(100) | | 직함 (선택) |
| `role` | VARCHAR(20) | | 역할. 아래 [역할](#역할-role) 참고 |
| `enabled` | BOOLEAN | | `false`면 로그인 불가 |
| `created_at` | TIMESTAMP | | 가입 시각 |

#### 역할 (role)

| 값 | 화면 이름 | 누구 | 할 수 있는 것 |
|---|---|---|---|
| `ORG_ADMIN` | 조직 관리자 | 고객 조직의 관리자 | 팀원 관리, 결제, API 키 발급·폐기, 로그 조회 |
| `DEVELOPER` | 개발자 | 고객 조직의 개발자 | API 키 발급·폐기, 로그 조회 |
| `PLATFORM_OPS` | 플랫폼 운영자 | VERIGATE 직원 | 관리자 콘솔(`/admin`) — 전체 조직 조회·정지, 보안 규칙 관리 |

회원 > 팀 화면의 역할 선택에는 `조직 관리자`, `개발자` 두 개만 나옵니다. `플랫폼 운영자`는 VERIGATE 내부 계정이라 고객 팀원 목록에 들어가지 않습니다.

### api_key — API 키

외부 API(`/v1/**`)를 부를 때 `X-API-Key` 헤더에 넣는 키입니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | 자동 증가 |
| `tenant_id` | VARCHAR(32) | FK → tenant | 소유 조직 (인덱스 `idx_api_key_tenant`) |
| `name` | VARCHAR(100) | | 키 이름 (예: `prod-backend`) |
| `key_prefix` | VARCHAR(20) | | 화면에 보여 줄 앞부분 (예: `vg_live_98a1…`) |
| `key_hash` | CHAR(64) | UK | 키 원문의 SHA-256. 원문은 발급 직후 한 번만 보여 주고 저장하지 않음. 인증할 때 이 컬럼으로 찾음 |
| `scopes` | VARCHAR(500) | | 쓸 수 있는 API를 쉼표로 나열 (예: `domain:inspect,secret:scan`) |
| `rate_per_minute` | INT | | 분당 호출 한도. 넘으면 429 |
| `status` | VARCHAR(20) | | `ACTIVE` / `REVOKED`(폐기). 폐기해도 행은 지우지 않음 |
| `expires_at` | DATE | | 만료일. 비어 있으면 만료 없음 |
| `created_at` | TIMESTAMP | | 발급 시각 |
| `last_used_at` | TIMESTAMP | | 마지막 사용 시각 |

`scopes`에 들어갈 수 있는 값: `domain:inspect`, `reliability:probe`, `secret:scan`, `webhook:verify`, `sentinel:write`, `security:eval`

### audit_log — 감사 기록

누가 언제 무엇을 했는지 남기는 기록입니다. 추가만 하고 수정·삭제하지 않습니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | 자동 증가 |
| `tenant_id` | VARCHAR(32) | (FK 없음) | 대상 조직. 비어 있으면 플랫폼 전체 작업 |
| `action` | VARCHAR(50) | | 작업 종류. `AuditAction` enum 이름: `SIGNUP`, `ISSUE_API_KEY`, `REVOKE_API_KEY`, `ROTATE_API_KEY`, `INCIDENT_CREATED` |
| `action` | VARCHAR(50) | | 작업 종류. `AuditAction` enum 이름: `SIGNUP`, `ISSUE_API_KEY`, `REVOKE_API_KEY`, `ROTATE_API_KEY` |
| `result` | VARCHAR(10) | | `SUCCESS` / `FAILURE` (기본 `SUCCESS`). 실패한 시도도 남긴다 |
| `target` | VARCHAR(300) | | 대상 (예: `vg_live_98a1 (prod-backend)`). 키 원문처럼 보이는 값은 접두사만 남기고 가린다 |
| `request_id` | VARCHAR(64) | | 요청 추적 번호 (`X-Request-Id`). 요청 밖에서 기록하면 비어 있음 |
| `ip` | VARCHAR(45) | | 연결된 상대 IP (IPv6 포함 길이). `X-Forwarded-For`는 위조 가능해서 쓰지 않음 |
| `created_at` | TIMESTAMP | | 기록 시각 |

인덱스 `idx_audit_log_tenant (tenant_id, id)`: 조직별 최신순 조회용.

**FK를 걸지 않은 이유**: 감사 기록은 조직이나 계정이 지워진 뒤에도 남아야 합니다. FK를 걸면 조직 삭제가 막히거나 기록이 같이 지워집니다. 그래서 `actor`에도 계정 ID 대신 이메일을 그대로 남깁니다.

지금 기록은 쌓이지만 포털의 감사 로그 화면은 아직 데모 데이터를 보여 줍니다.

---

## 2. 추가 예정 테이블 (설계안)

아직 DB에 없는 테이블입니다. 지금 JS에 들어 있는 데모 데이터의 모양을 보고 잡은 설계라서, 실제로 만들 때 바뀔 수 있습니다.

### 2-1. 계정·팀

```mermaid
erDiagram
    plan ||--o{ tenant : ""
    tenant ||--o{ account : ""
    tenant ||--o{ team_invitation : ""
    account ||--o{ team_invitation : ""
    account ||--o| account_mfa : ""

    plan["plan (요금제)"] {
        varchar code PK
    }
    tenant["tenant (조직)"] {
        varchar id PK
        varchar plan FK
    }
    account["account (사용자)"] {
        bigint id PK
        varchar tenant_id FK
    }
    team_invitation["team_invitation (팀 초대)"] {
        bigint id PK
        varchar tenant_id FK
        bigint invited_by FK
        char token_hash UK
    }
    account_mfa["account_mfa (2단계 인증)"] {
        bigint account_id PK, FK
    }
```

**plan — 요금제**. 지금은 플랜별 한도와 가격이 JS와 코드에 흩어져 있어서 한 곳에 모읍니다. `tenant.plan`이 이 테이블을 가리키게 됩니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `code` | VARCHAR(20) | PK | `FREE` / `STARTER` / `PRO` / `ENTERPRISE` |
| `monthly_quota` | INT | | 월 호출 한도 (예: PRO 300,000) |
| `rate_limit_rpm` | INT | | 이 플랜에서 키에 줄 수 있는 최대 분당 호출 수 |
| `log_retention_days` | INT | | 호출 기록 보관 일수 |
| `price_cents` | INT | | 월 요금 (센트 단위, $149 → 14900) |
| `modules` | VARCHAR(500) | | 쓸 수 있는 API scope 목록 |
| `active` | BOOLEAN | | 신규 가입 화면에 보일지 여부 |

**team_invitation — 팀 초대**. 초대 메일의 링크 토큰도 API 키처럼 해시만 저장합니다. 초대받은 사람이 수락하면 `account`를 만들고 상태를 `ACCEPTED`로 바꿉니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `tenant_id` | VARCHAR(32) | FK → tenant | 초대한 조직 |
| `email` | VARCHAR(200) | | 초대받는 사람 |
| `role` | VARCHAR(20) | | 가입하면 받을 역할 (`ORG_ADMIN` / `DEVELOPER`) |
| `token_hash` | CHAR(64) | UK | 초대 링크 토큰의 SHA-256 |
| `invited_by` | BIGINT | FK → account | 초대한 사람 |
| `status` | VARCHAR(20) | | `PENDING` / `ACCEPTED` / `EXPIRED` / `CANCELED` |
| `expires_at` | TIMESTAMP | | 링크 만료 시각 |
| `created_at` | TIMESTAMP | | |

**account_mfa — 2단계 인증**. 2단계 인증을 켠 계정만 행이 생깁니다 (계정 하나에 0개 또는 1개).

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `account_id` | BIGINT | PK, FK → account | |
| `totp_secret_enc` | VARCHAR(200) | | OTP 앱 시크릿. 로그인 때 다시 꺼내 써야 해서 해시가 아니라 **암호화**해서 저장 |
| `enabled` | BOOLEAN | | |
| `enrolled_at` | TIMESTAMP | | 등록 시각 |
| `last_verified_at` | TIMESTAMP | | 마지막 인증 성공 시각 |

**로그인 세션 목록**(회원 > 프로필의 "활성 세션")은 테이블을 직접 만들지 않고 **Spring Session JDBC**를 쓰는 것을 권장합니다. 라이브러리가 `SPRING_SESSION` 테이블을 만들고, 사용자별 세션 조회와 강제 로그아웃 기능을 제공합니다.

### 2-2. 결제·사용량

```mermaid
erDiagram
    api_key["api_key (API 키)"]
    plan["plan (요금제)"]
    tenant["tenant (조직)"]
    plan ||--o{ subscription : ""
    tenant ||--o{ subscription : ""
    subscription ||--o{ invoice : ""
    api_key ||--o{ api_call_log : ""
    api_key ||--o{ usage_daily : ""

    subscription["subscription (구독)"] {
        bigint id PK
        varchar tenant_id FK
        varchar plan_code FK
    }
    invoice["invoice (청구서)"] {
        bigint id PK
        varchar invoice_no UK
        bigint subscription_id FK
    }
    api_call_log["api_call_log (API 호출 기록)"] {
        bigint id PK
        varchar tenant_id FK
        bigint api_key_id FK
    }
    usage_daily["usage_daily (일별 사용량)"] {
        varchar tenant_id PK
        bigint api_key_id PK, FK
        date day PK
    }
```

**subscription — 구독**. 조직이 어떤 플랜을 언제부터 언제까지 쓰는지 기록합니다. 플랜을 바꾸면 새 행이 생겨서 이력이 남습니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `tenant_id` | VARCHAR(32) | FK → tenant | |
| `plan_code` | VARCHAR(20) | FK → plan | |
| `status` | VARCHAR(20) | | `TRIALING`(체험) / `ACTIVE` / `PAST_DUE`(연체) / `CANCELED` |
| `current_period_start` | DATE | | 이번 결제 기간 시작일 |
| `current_period_end` | DATE | | 이번 결제 기간 종료일 |
| `provider_customer_id` | VARCHAR(100) | | 결제사(Stripe, 토스페이먼츠 등)의 고객 ID |
| `provider_subscription_id` | VARCHAR(100) | | 결제사의 구독 ID |
| `created_at` | TIMESTAMP | | |

**invoice — 청구서**. 회원 > 결제 화면의 청구서 목록입니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `invoice_no` | VARCHAR(30) | UK | 화면에 보이는 번호 (예: `INV-2026-12`) |
| `tenant_id` | VARCHAR(32) | FK → tenant | |
| `subscription_id` | BIGINT | FK → subscription | |
| `plan_code` | VARCHAR(20) | (FK 없음) | 청구 당시 플랜. 나중에 플랜이 바뀌어도 과거 청구서는 그대로 보여야 해서 값만 복사해 둠 |
| `amount_cents` | INT | | 금액 (센트) |
| `currency` | CHAR(3) | | `USD` 등 |
| `status` | VARCHAR(20) | | `OPEN` / `PAID` / `VOID` / `FAILED` |
| `period_start`, `period_end` | DATE | | 청구 기간 |
| `paid_at` | TIMESTAMP | | 결제 완료 시각 |
| `provider_invoice_id` | VARCHAR(100) | | 결제사의 청구서 ID |

**api_call_log — API 호출 기록**. 포털의 "감사 로그" 화면과 대시보드 지표의 원본입니다. 호출마다 한 행이라 가장 빨리 커지는 테이블입니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `tenant_id` | VARCHAR(32) | FK → tenant | |
| `api_key_id` | BIGINT | FK → api_key | 어떤 키로 불렀는지 |
| `method` | VARCHAR(10) | | `POST` 등 |
| `endpoint` | VARCHAR(100) | | 예: `/v1/domain/inspect` |
| `status_code` | INT | | 200, 401, 422, 429 … |
| `verdict` | VARCHAR(50) | | 결과 요약 (예: `VERIFIED`, `SSRF_TARGET_BLOCKED`) |
| `latency_ms` | INT | | 응답 시간 |
| `client_ip` | VARCHAR(45) | | 호출한 IP |
| `created_at` | TIMESTAMP | | 호출 시각 |

PostgreSQL에서는 월별로 테이블을 나눠(파티션) 두고, 플랜의 보관 기간이 지난 달은 통째로 지웁니다.

**usage_daily — 일별 사용량**. 대시보드와 월 한도 검사가 매번 호출 기록 전체를 세지 않도록 하루 단위로 미리 합쳐 둔 표입니다. (조직, 키, 날짜)가 하나의 PK입니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `tenant_id` | VARCHAR(32) | PK | |
| `api_key_id` | BIGINT | PK, FK → api_key | |
| `day` | DATE | PK | |
| `calls` | BIGINT | | 호출 수 |
| `blocked` | BIGINT | | 보안 차단 수 (401/403/422/429) |
| `p95_latency_ms` | INT | | 느린 쪽 5%를 뺀 최대 응답 시간 |

분당 호출 한도(429)는 이 표가 아니라 메모리(지금) 또는 Redis(서버 여러 대일 때)에서 셉니다.

### 2-3. 보안 모듈·운영

```mermaid
erDiagram
    api_key["api_key (API 키)"]
    tenant["tenant (조직)"]
    tenant ||--o{ ip_allowlist : ""
    api_key ||--o{ domain_report : ""
    tenant ||--o{ incident : ""
    detection_rule ||--o{ incident : ""

    ip_allowlist["ip_allowlist (허용 IP)"] {
        bigint id PK
        varchar tenant_id FK
    }
    domain_report["domain_report (도메인 검사 결과)"] {
        bigint id PK
        varchar tenant_id FK
        bigint api_key_id FK
    }
    detection_rule["detection_rule (탐지 규칙)"] {
        varchar id PK
    }
    incident["incident (보안 사건)"] {
        bigint id PK
        varchar incident_no UK
        varchar tenant_id FK
        varchar rule_id FK
    }
```

**ip_allowlist — 허용 IP**. 조직이 등록한 IP 대역에서 온 요청만 API 키를 받아 줍니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `tenant_id` | VARCHAR(32) | FK → tenant | |
| `cidr` | VARCHAR(43) | | IP 대역 (예: `203.0.113.0/24`) |
| `memo` | VARCHAR(100) | | 메모 (예: "사무실") |
| `created_by` | VARCHAR(200) | | 등록한 사람 이메일 |
| `created_at` | TIMESTAMP | | |

**domain_report — 도메인 검사 결과**. `/v1/domain/inspect` 결과를 저장해서 포털에서 다시 볼 수 있게 합니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `tenant_id` | VARCHAR(32) | FK → tenant | |
| `api_key_id` | BIGINT | FK → api_key | |
| `domain` | VARCHAR(255) | | 검사한 도메인 |
| `grade` | VARCHAR(2) | | `A` / `B` / `C` / `F` |
| `score` | INT | | 0–100 |
| `report_json` | TEXT | | DNS·TLS·보안 헤더 상세 (항목이 늘어날 수 있어 JSON 한 칸에) |
| `created_at` | TIMESTAMP | | |

**detection_rule — 탐지 규칙**. 관리자 콘솔의 플랫폼 보안 규칙입니다. 모든 조직에 공통이라 조직 ID가 없습니다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | VARCHAR(30) | PK | 예: `RULE-SSRF-01` |
| `name` | VARCHAR(100) | | 규칙 이름 |
| `description` | VARCHAR(500) | | 설명 |
| `enabled` | BOOLEAN | | 켜짐/꺼짐. 바꿀 때마다 `audit_log`에 기록 |
| `updated_by` | VARCHAR(200) | | 마지막으로 바꾼 운영자 |
| `updated_at` | TIMESTAMP | | |

**incident — 보안 사건**. 규칙에 걸린 의심 활동입니다 (포털의 SentinelOps 화면).

> 구현 현황: `detection_rule`과 `incident`는 SentinelOps 1차(`POST /v1/sentinel/events`)에서 구현했다. 규칙의 `enabled`는 사건 접수 때 반영하고, 사건이 만들어지면 감사 기록을 남긴다. 아래 표는 설계안이며, 실제 컬럼은 `src/main/resources/db/schema.sql`이 기준이다. 규칙 켜기·끄기를 바꾸는 API, 사건 목록·상태 변경 API, 포털 연결은 다음 작업이다.

| 컬럼 | 타입 | 키 | 설명 |
|---|---|---|---|
| `id` | BIGINT | PK | |
| `incident_no` | VARCHAR(20) | UK | 화면에 보이는 번호 (예: `INC-9012`) |
| `tenant_id` | VARCHAR(32) | FK → tenant | |
| `rule_id` | VARCHAR(30) | FK → detection_rule | 어떤 규칙에 걸렸는지 |
| `severity` | VARCHAR(10) | | `LOW` / `MEDIUM` / `HIGH` / `CRITICAL` |
| `title` | VARCHAR(300) | | 요약 |
| `status` | VARCHAR(20) | | `OPEN` / `INVESTIGATING`(조사 중) / `RESOLVED` |
| `created_at` | TIMESTAMP | | |
| `resolved_at` | TIMESTAMP | | 해결 시각 |

기존 테이블에 더할 컬럼:

| 테이블 | 추가 | 용도 |
|---|---|---|
| `tenant` | `isolation_mode` | 관리자 콘솔의 격리 방식 표시 (`ROW_ID` / `ROW_ID_CIDR` / `DEDICATED_SCHEMA`) |
| `api_key` | `status`에 `LOCKED` 값, `risk_score` INT | 관리자가 의심 키를 잠그는 기능, 위험 점수 |
| `audit_log` | `actor_role`, `client_ip` | 운영자 작업 기록까지 한 테이블로 합치기 |

### 2-4. 공개 상태 페이지

```mermaid
erDiagram
    status_component ||--o{ status_daily : ""

    status_component["status_component (구성 요소)"] {
        varchar id PK
    }
    status_daily["status_daily (일별 가동률)"] {
        varchar component_id PK, FK
        date day PK
    }
    status_subscriber["status_subscriber (알림 구독자)"] {
        bigint id PK
        varchar target UK
    }
```

공개 화면이라 이 세 테이블에는 조직 ID가 없습니다.

| 테이블 | 컬럼 | 설명 |
|---|---|---|
| `status_component` 구성 요소 | `id` (PK, 예: `gateway`), `name`, `display_order` | 상태 페이지에 나오는 항목 (API Gateway, 도메인 검사 …) |
| `status_daily` 일별 가동률 | `component_id` + `day` (PK), `uptime_pct`, `avg_latency_ms`, `state` | 하루 한 줄. `state`는 `OPERATIONAL` / `DEGRADED` / `OUTAGE` |
| `status_subscriber` 알림 구독자 | `id` (PK), `channel`, `target` (UK), `confirmed`, `created_at` | `channel`은 `EMAIL` / `WEBHOOK`. 이메일은 확인 메일을 눌러야 `confirmed = true` |

웹훅 URL로 알림을 보낼 때도 SSRF 검사(`SsrfGuard`)를 거쳐야 합니다. 등록할 때 한 번, 보낼 때 한 번 검사합니다 (그 사이 DNS가 바뀔 수 있음).

---

## 3. 설계 원칙

| 원칙 | 내용 |
|---|---|
| 조직 데이터에는 전부 `tenant_id` | 모든 조회·수정 쿼리에 `WHERE tenant_id = 현재 조직`을 붙입니다. 다른 조직 데이터의 ID를 넣으면 403이 아니라 404를 돌려줘서 있는지조차 알려 주지 않습니다 |
| 비밀값은 원문 저장 안 함 | 비교만 하면 되는 값(API 키, 초대 토큰)은 SHA-256, 비밀번호는 BCrypt, 다시 꺼내 써야 하는 값(OTP 시크릿, 웹훅 서명 키)은 암호화 |
| 기록은 지우지 않음 | `audit_log`, `invoice`, `api_call_log`는 추가만 합니다. 키 폐기도 삭제가 아니라 `status = 'REVOKED'` |
| 화면에 보이는 ID는 추측 어렵게 | 화면·URL에는 `ten_…`, `INV-…`, `INC-…` 같은 값, 테이블끼리 연결은 내부 숫자 ID |
| 상태 값은 VARCHAR | DB enum 타입은 값 추가가 번거로워서 VARCHAR로 두고, 허용 값은 코드에서 검사 (PostgreSQL 전환 후 `CHECK` 제약 추가) |
| 이름 규칙 | 테이블·컬럼은 단수형 snake_case, 시각은 `*_at`, 날짜는 `day` 또는 `*_start`/`*_end`, FK는 `참조테이블_id` |

## 4. PostgreSQL 전환 시 바꿀 것

| 항목 | 지금 (H2) | 바꾼 뒤 |
|---|---|---|
| 스키마 관리 | 시작할 때 `schema.sql` 실행 | **Flyway** 마이그레이션 (`V1__init.sql`, `V2__team_invitation.sql` …). 변경 이력이 남고 운영 DB에 안전하게 적용 |
| 시각 타입 | `TIMESTAMP` | `TIMESTAMPTZ` (시간대 포함) |
| JSON | `TEXT` | `JSONB` |
| 큰 로그 테이블 | 일반 테이블 | `api_call_log` 월별 파티션, 보관 기간 지난 달 삭제 |
| 상태 값 검사 | 코드에서만 | `CHECK` 제약 추가 |
| 조직 격리 (선택) | 쿼리의 `WHERE tenant_id` | PostgreSQL **Row Level Security** — 쿼리에서 조건을 빠뜨려도 DB가 막아 줌 |
