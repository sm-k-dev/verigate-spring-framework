# VERIGATE API 계약 — 오류 응답과 SentinelOps 이벤트 수신

모든 오류는 아래 **같은 JSON 형식**으로 내려간다. (구현: `common/web/ApiError`, `ErrorCode`, `ApiExceptionHandler`)

```json
{
  "status": 400,
  "error": "VALIDATION_FAILED",
  "message": "email: 올바른 이메일 형식이어야 합니다",
  "path": "/api/signup",
  "timestamp": "2026-12-10T12:00:00+09:00",
  "requestId": "b3f1c2e4-...",
  "errors": [{ "field": "email", "message": "올바른 이메일 형식이어야 합니다" }]
}
```

| 필드 | 설명 |
|---|---|
| `status` | HTTP 상태 코드 |
| `error` | 기계가 읽는 오류 코드(아래 표). 클라이언트는 이 값으로 분기한다 |
| `message` | 사람이 읽는 설명. 문구는 바뀔 수 있으니 분기에 쓰지 않는다 |
| `path` | 요청 경로 |
| `timestamp` | ISO-8601 (오프셋 포함) |
| `requestId` | 요청 추적 번호. 응답 헤더 `X-Request-Id`와 같은 값이고 서버 로그에도 찍힌다. 문의 시 이 번호를 알려 주면 로그를 바로 찾는다. 클라이언트가 `X-Request-Id`를 보내면(영문·숫자·`._-`, 64자 이하) 그대로 쓰고, 아니면 서버가 새로 만든다 |
| `errors` | 입력 검증 실패 시에만 존재. 필드별 위반 목록 |

## 오류 코드

새 코드는 **반드시 `ErrorCode` enum에만 추가**한다. 문자열 코드를 코드 곳곳에 직접 쓰지 않는다.

| 코드 | HTTP | 의미 | 발생 위치 |
|---|---|---|---|
| MISSING_API_KEY | 401 | `X-API-Key` 헤더 없음 | 보안 필터 |
| INVALID_API_KEY | 401 | 존재하지 않는 키 | 보안 필터 |
| KEY_REVOKED | 401 | 폐기된 키로 호출. (키 로테이션 시도에서는 409 — 아래 참고) | 보안 필터 / ApiKeyService |
| KEY_EXPIRED | 401 | 만료된 키 | 보안 필터 |
| TENANT_SUSPENDED | 403 | 정지된 테넌트 | 보안 필터 |
| INSUFFICIENT_SCOPE | 403 | 키에 해당 모듈 스코프 없음 | 보안 설정 / 처리기 |
| FORBIDDEN | 403 | 그 밖의 권한 없음 | 처리기 |
| RATE_LIMITED | 429 | 분당 호출 한도 초과 | 보안 필터 |
| VALIDATION_FAILED | 400 | 요청 본문/파라미터 검증 실패 (`errors[]` 포함) | 처리기 |
| MALFORMED_JSON | 400 | JSON 파싱 불가 | 처리기 |
| MISSING_PARAMETER | 400 | 필수 쿼리 파라미터 없음 | 처리기 |
| INVALID_PARAMETER | 400 | 파라미터 타입 불일치 | 처리기 |
| INVALID_URL | 400 | URL 형식 오류 | ReliabilityProbeController |
| SSRF_TARGET_BLOCKED | 422 | 내부망 등 차단 대상 | 처리기 |
| NOT_FOUND | 404 | 없는 API 경로 | 프로토콜 처리기 |
| METHOD_NOT_ALLOWED | 405 | 허용되지 않는 HTTP 메서드 (`Allow` 헤더 포함) | 프로토콜 처리기 |
| UNSUPPORTED_MEDIA_TYPE | 415 | 지원하지 않는 Content-Type | 처리기 |
| NOT_ACCEPTABLE | 406 | 제공할 수 없는 Accept | 처리기 |
| KEY_NOT_FOUND | 404 | API Key 없음 | ApiKeyService |
| EMAIL_TAKEN | 409 | 이미 가입된 이메일 | SignupService |
| ORG_TAKEN | 409 | 이미 쓰는 조직 이름 | SignupService |
| INTERNAL_ERROR | 500 | 예기치 못한 서버 오류 (내부 메시지는 노출하지 않음) | 처리기 |

### 알려진 예외: KEY_REVOKED
같은 코드가 "폐기된 키로 호출(401)"과 "폐기된 키를 로테이션하려 함(409)" 두 곳에서 쓰인다.
기존 동작을 유지하려고 `new ApiException(ErrorCode.KEY_REVOKED, HttpStatus.CONFLICT, ...)`로 상태를 덮어썼다.
팀에서 코드를 분리할지(예: `KEY_ALREADY_REVOKED`) 정하면 정리한다.

## 요청 제한 헤더 (`/v1/**`)

인증된 키로 호출하면 **성공·429 모두** 아래 헤더가 붙는다. 한도는 키마다 분 단위(고정 창, UTC 기준 매 분 0초에 초기화)로 센다.

| 헤더 | 설명 | 예 |
|---|---|---|
| `X-RateLimit-Limit` | 이 키의 분당 한도 (`api_key.rate_per_minute`) | `60` |
| `X-RateLimit-Remaining` | 이번 호출 이후 이번 분에 더 보낼 수 있는 횟수 (최소 0) | `59` |
| `X-RateLimit-Reset` | 이번 분이 끝날 때까지 남은 **초** (1~60, 올림) | `42` |
| `Retry-After` | **429일 때만**. 다시 호출해도 되는 시점까지 남은 초. `X-RateLimit-Reset`과 같은 값 | `42` |

401/403(키 없음·잘못된 키·폐기·만료·정지 테넌트)은 한도를 세기 전에 거절되므로 이 헤더가 없다.
서버가 여러 대가 되면 카운터를 Redis로 옮겨야 한다 (지금은 서버 메모리).

## SentinelOps 이벤트 수신 (`POST /v1/sentinel/events`)

필요 스코프: `sentinel:write`. 고객사는 요청 본문이 아니라 **API 키가 속한 조직**으로 정해진다. 본문으로 조직 값을 받지 않는다.

요청:

```json
{ "eventType": "SSRF_ATTEMPT" }
```

| 상황 | HTTP | 본문 |
|---|---|---|
| 규칙이 있는 이벤트 → 사건 생성 | 201 | `{ "incidentCreated": true, "incidentNo": "INC-XXXXXXXXXXXX", "message": "..." }` |
| 규칙이 없거나 꺼져 있는 이벤트 (오류가 아님) | 200 | `{ "incidentCreated": false, "incidentNo": null, "message": "..." }` |
| `eventType`이 비었거나 50자 초과 | 400 | `VALIDATION_FAILED` |
| 키 없음 / 잘못된 키 | 401 | `MISSING_API_KEY` / `INVALID_API_KEY` |
| `sentinel:write` 스코프 없음 | 403 | `INSUFFICIENT_SCOPE` |

현재 규칙(`eventType`): `SSRF_ATTEMPT`(HIGH), `SECRET_LEAK`(CRITICAL), `KEY_BRUTE_FORCE`(MEDIUM). 사건의 위험도는 요청자가 정하지 않고 규칙에서 가져온다.
규칙이 없는 이벤트를 404로 돌려주지 않는 이유: 정상 이벤트 대부분은 사건이 아니라서, 오류로 두면 호출하는 쪽이 재시도하거나 오류로 집계하게 된다.
규칙은 `detection_rule.enabled`로 켜고 끈다. 사건이 만들어질 때마다 감사 기록(`INCIDENT_CREATED`)이 남는다.

## 알려 두는 범위
- 404/405/415/406은 **API 경로(`/v1/**`, `/portal/api/**`)에서만** 이 형식이다. 화면(JSP) 경로의 오류는 기존 오류 페이지 방식 그대로다.
- 보안 필터 오류는 `ApiErrorWriter`, 컨트롤러 구간 오류는 `ApiExceptionHandler`/`ApiProtocolExceptionHandler`가 쓴다. 둘 다 같은 `ErrorCode`·`ApiError`를 쓰므로 형식이 같다.
