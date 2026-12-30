# Framework 작업 중 신경 쓸 점 (Boot 4 이관 대비)

> **상태: 팀 합의 전 제안.** Framework 단계를 마친 뒤 Boot 4로 옮길 때 빠뜨리거나 헷갈리지 않도록 정리한 체크리스트다.
> 저장소 간 기술 차이는 Boot 저장소의 `docs/FRAMEWORK_VS_BOOT.md`에 있다. 이 문서는 "지금 Framework에서 무엇을 조심할지"만 다룬다.
> 역할 문자와 GitHub 아이디의 대응은 `docs/TEAM.md`를 본다.

## 1. 기본 원칙
- 이관은 **각자 만든 기능을 각자 Boot로 옮기는 것**이 기본이다. 공통 스타터 오류만 `@sm-k-dev`가 먼저 맞춰 두었다.
- Boot 이관은 Framework 단계가 끝난 뒤에 한다. 그 사이에는 Framework 작업에 집중한다.
- "이해하지 못한 코드는 병합하지 않는다" 규칙은 이관 PR에도 그대로 적용한다.

## 2. 지금 Boot에 이미 맞춰 둔 것 (스타터)
| 항목 | Framework PR | Boot PR |
|---|---|---|
| `ErrorCode` enum과 표준 예외 처리 | #3, #4 | #4 |
| 요청 추적 번호(`requestId`) | #4 | #6 |
| 감사 로그 강화(`AuditAction`, 결과·requestId·IP, 키 마스킹) | #5 | #7 |

## 3. 아직 Boot에 옮기지 않은 것 (담당자가 이관)
Framework `main`에 병합될 때마다 아래 표에 한 줄씩 추가한다. 표는 PR에서 함께 고친다.

| 기능 | 만든 사람 | Framework PR | Boot 이관 상태 |
|---|---|---|---|
| 요청 제한 헤더 `X-RateLimit-*` | `@Jaegulas` (이탈, `@sm-k-dev`가 이관) | #9 | 미이관 |
| API 키 목록·폐기·로테이션 테넌트 격리 테스트 | `@sanghui4542-ship-it` | #6, #7 | 이관됨(Boot [#8](https://github.com/sm-k-dev/verigate-spring-boot4/pull/8)). #8에서 검증하는 범위는 다른 고객사의 API 키 폐기 차단이다. |
| 로테이션 전후 인증 동작 테스트 | `@sanghui4542-ship-it` | #10 | 미이관 |
| API 키 만료 테스트 | `@sanghui4542-ship-it` | #11 | 미이관 |
| API 키 공통 시계와 90일 만료 정책 검증 | `@sanghui4542-ship-it` | [Clock 작업 PR](https://github.com/sm-k-dev/verigate-spring-framework/pulls?q=is%3Apr+head%3Arefactor%2Fauth-api-key-clock) | 미이관. 발급·로테이션, 인증 필터, 화면의 `serverToday`에 같은 `Clock`을 주입한다. 운영은 `Clock.systemDefaultZone()`, 통합 테스트는 `@Primary`로 지정한 `Clock.fixed`를 사용한다. 만료일 당일까지 유효하며 발급일과 로테이션일 각각 90일 뒤가 만료일이다. 로테이션 테스트는 기존 만료일을 전날로 바꾼 뒤 반환값과 DB 저장값을 모두 검증한다. |
| 고객사 재활성화 후 API 키 인증 테스트 | `@sanghui4542-ship-it` | #15 | 미이관. Boot의 `JdbcClient`로 이관하면 MyBatis 세션 캐시 초기화(`SqlSessionTemplate.clearCache()`)는 불필요 |
| 포털 API 키 만료 표시 | `@sanghui4542-ship-it` | #19 | 미이관. Boot에서는 JSP·JSPF의 화면과 서버 날짜 전달을 `templates/`에, `keys.js`와 `portal.js`를 `static/`에 옮긴다. 만료일 당일은 유효하며 만료 키는 활성 집계에서 제외하고 로테이션은 허용한다. `src/test/js` 단위 테스트도 함께 이관하고, 테스트에서는 `keysPath`만 Boot의 `static/` 아래 `keys.js` 경로로 변경한다. |
| 비밀번호 전체 마스킹 | `@sanghui4542-ship-it` | #20 | 미이관. `SecretScanController`의 마스킹 로직과 통합 테스트를 Boot로 옮긴다. `PASSWORD_PATTERN`의 `value` 그룹으로 찾은 비밀번호 범위를 `BitSet`에 기록하고, 이 범위와 겹치는 탐지 결과는 모두 가린다. 같은 문자열이 비밀번호와 AWS 키로 동시에 탐지되면 결과 두 건을 각각 유지하고 두 값 모두 `****`로 표시한다. 겹치지 않는 키는 기존 부분 마스킹을 유지한다. |
| SentinelOps 사건 접수 (`detection_rule`·`incident`, `POST /v1/sentinel/events`) | `@sm-k-dev` | #22 | 미이관. MyBatis 매퍼는 Boot의 `JdbcClient`로 바꾼다. 오류 응답은 `$.error`가 아니라 `$.code`다. 규칙 없는 이벤트는 오류가 아니라 200으로 두는 설계를 유지한다. 멀티 파라미터 매퍼가 `-parameters`에 기대던 부분을 확인한다. 규칙 `enabled`는 매 요청마다 `detection_rule`에서 읽고, 규칙 행이 없으면 꺼진 것으로 본다. 사건 저장과 감사 기록(`INCIDENT_CREATED`, actor는 `api-key:이름#키번호`)은 같은 `@Transactional`로 묶는다. 시더(`insertRuleIfAbsent`)는 운영 DB로 가면 규칙 이름·설명 변경이 반영되지 않고 서버가 동시에 뜨면 규칙이 중복 등록될 수 있어서 Boot 이관 때 함께 검토한다. |

## 4. Framework 작업 중 지킬 점
1. **오류는 `ErrorCode`에만 추가한다.** 이름은 두 저장소가 같고, 응답 모양만 다르다(`$.error` ↔ `$.code`). 문자열로 코드를 직접 만들지 않는다.
2. **감사 로그 작업 종류는 `AuditAction`에만 추가한다.** 문자열을 직접 넘기지 않는다.
3. **`docs/API_CONTRACT.md`를 함께 고친다.** 오류 코드나 응답 헤더를 바꾸면 계약 문서도 같은 PR에서 바꾼다. Boot가 같은 문서를 따라간다.
4. **DB 스키마를 바꾸면 사전 공유한다.** `schema.sql`은 두 저장소에 같은 내용으로 있고 `db/`는 `@sanghui4542-ship-it`가 코드 오너다.
5. **Framework에만 있는 방식에 기대지 않는다.** 아래는 Boot에서 바뀌므로, 새로 쓸 때 "Boot에서는 어떻게 되는지"를 PR에 한 줄 적는다.
   - MyBatis 매퍼의 SQL (Boot는 `JdbcClient`)
   - `web.xml`의 필터 순서 (Boot는 `FilterRegistrationBean`의 order)
   - JSP 뷰 (Boot는 Thymeleaf)
   - `@PropertySource`로 읽는 설정 (Boot는 `application.yml`과 `VerigateProperties`)
6. **테스트는 이관하기 쉽게 쓴다.** 검증하는 내용(상태 코드, `ErrorCode` 이름)과 환경 설정(`@SpringJUnitWebConfig`, `@ContextHierarchy`)을 한 테스트 안에서 섞어 쓰지 않는다. 오류 본문을 확인하는 줄은 `$.error` 한 곳에 모아 두면 Boot에서 `$.code`로 바꾸기 쉽다.
7. **시간에 기댄 테스트는 `Clock` 주입을 고려한다.** `LocalDate.now()`나 분 단위 창에 의존하면 자정이나 분 경계에서 드물게 실패한다 (Boot에서도 같다).

## 5. PR 쓸 때
- PR 본문의 "리뷰 요청 포인트" 끝에 **"Boot 이관 필요 여부: 필요 / 불필요 (이유)"** 한 줄을 넣는다.
- 이관이 필요한 PR은 병합 후 3절의 표에 한 줄을 추가한다.

## 6. 이관 직전 점검
- [ ] 3절 표의 모든 항목에 "이관 완료" 또는 "이관 안 함(이유)"가 적혀 있다.
- [ ] 두 저장소의 `docs/API_CONTRACT.md`와 `schema.sql`이 같은 오류 코드와 컬럼을 가리킨다.
- [ ] 두 저장소의 `./mvnw verify`, `./gradlew build`가 각각 통과한다.
- [ ] 이관한 테스트가 Framework와 **같은 시나리오를 같은 기대값으로** 검증한다.
