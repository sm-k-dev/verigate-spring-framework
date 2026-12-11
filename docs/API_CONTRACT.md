# VERIGATE API 계약 — 오류 응답

모든 오류는 아래 **같은 JSON 형식**으로 내려간다. (구현: `common/web/ApiError`, `ErrorCode`, `ApiExceptionHandler`)

```json
{
  "status": 400,
  "error": "VALIDATION_FAILED",
  "message": "email: 올바른 이메일 형식이어야 합니다",
  "path": "/api/signup",
  "timestamp": "2026-12-10T12:00:00+09:00",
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
| KEY_NOT_FOUND | 404 | API Key 없음 | ApiKeyService |
| EMAIL_TAKEN | 409 | 이미 가입된 이메일 | SignupService |
| ORG_TAKEN | 409 | 이미 쓰는 조직 이름 | SignupService |
| INTERNAL_ERROR | 500 | 예기치 못한 서버 오류 (내부 메시지는 노출하지 않음) | 처리기 |

### 알려진 예외: KEY_REVOKED
같은 코드가 "폐기된 키로 호출(401)"과 "폐기된 키를 로테이션하려 함(409)" 두 곳에서 쓰인다.
기존 동작을 유지하려고 `new ApiException(ErrorCode.KEY_REVOKED, HttpStatus.CONFLICT, ...)`로 상태를 덮어썼다.
팀에서 코드를 분리할지(예: `KEY_ALREADY_REVOKED`) 정하면 정리한다.

## 아직 다루지 않는 것 (후속 작업)
- 핸들러가 없는 요청(404/405/415)은 `@RestControllerAdvice(annotations = RestController.class)` 범위 밖이라 이 형식이 아니다.
- 요청 추적용 `requestId` 없음.
- 보안 필터 오류는 `ApiErrorWriter`가 같은 형식으로 쓰지만, 처리기와 코드가 두 군데로 나뉘어 있다.
