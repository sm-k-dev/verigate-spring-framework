# VERIGATE 팀 역할과 담당

> **상태: 팀이 두 명(A·C)으로 줄어든 뒤의 담당을 기록한 문서다.** 원래 4명(A~D) 기준 제안에서, 참여하지 않는 B·D를 빼고 B의 업무는 C가,
> D의 업무는 A가 이어받았다. 합의가 끝나면 아래 "합의 상태"를 갱신한다.
> 실명·연락처는 적지 않는다. 사람은 GitHub 아이디로만 식별한다.
>
> Boot 저장소(`verigate-spring-boot4`)의 `docs/TEAM.md`와 내용이 같다. 역할·담당을 바꾸면 두 저장소를 함께 고친다.

## 1. 역할과 GitHub 아이디

| 역할 | GitHub 아이디 | 주요 영역 | 모듈·책임 |
|---|---|---|---|
| **A** | @sm-k-dev | 플랫폼 아키텍처·백엔드, 포털·배포 | 공통 API, SentinelOps, 요청 제한·사용량, Developer Portal, 배포·CI |
| **C** | @sanghui4542-ship-it | 보안·탐지 엔진, 인증·고객 격리 | API Key 인증, Security, Secret Leak Detector, Domain Security, API Reliability, 고객 격리 |

- 이탈한 B(@suhwan-yeh)와 D(@Jaegulas)는 더 이상 담당이 아니다. 두 사람의 커밋·PR 이력은 그대로 남는다.
- B의 업무(인증·Domain Security·Reliability)는 @sanghui4542-ship-it가, D의 업무(요청 제한·포털·배포)는 @sm-k-dev가 이어받았다.
- Webhook Security Gateway는 D의 업무였지만 두 명이 모두 맡기엔 범위가 커서, 착수 시점과 범위를 팀에서 다시 정한다 (담당: @sm-k-dev).

역할은 관심과 역량에 맞춰 조정한다. 바꾸면 이 표와 `.github/CODEOWNERS`, 아래 리뷰 짝을 함께 고친다.

## 2. 첫 3주 — 공통 기능 집중 (총 100~130인시)

두 사람이 공통 기능을 나눠 맡는다. 1주 초반에 인터페이스를 정하고, 2주 말에 최소 인증·격리 연동, 3주 말에 공통 기능 완료를 목표로 한다.

| 역할 | 아이디 | 맡을 기능 | 교차 리뷰 |
|---|---|---|---|
| A | @sm-k-dev | 프로젝트 구조·공통 응답·예외·입력 검증, 감사 로그 기반, 요청 제한·사용량 측정, 로그 연동, 공통 API 예시 | @sanghui4542-ship-it가 공통 응답·로그·연동 확인 |
| C | @sanghui4542-ship-it | API Key 발급·인증·폐기·권한 연결, 인증 문서, 고객 식별·데이터 소유·접근 제어, 격리·인증 테스트 | @sm-k-dev가 인증·격리·권한 리뷰 |

- **2주 말 최소 기반**: 유효 키로 보호 API 호출, 무효·폐기 키 차단, 다른 고객 데이터 접근 차단을 증거로 확인한다.
- **3주 말 완료**: 요청 제한·사용량·감사 로그·문서·테스트까지 연결한다. 미완료 항목은 완료로 표시하지 않고 새 일정을 합의한다.

## 3. 3주 이후 — 모듈 병렬 개발 (제안)

| 기간 | A · @sm-k-dev (플랫폼·포털) | C · @sanghui4542-ship-it (보안·네트워크) |
|---|---|---|
| 4~6주 | SentinelOps, 포털 뼈대·배포 환경 | Security 이식, Domain Security |
| 7~8주 | SentinelOps·MVP 통합, 포털 연동 | Security·MVP 검증, Secret 착수, Reliability 최소 기능 |
| 9~10주 | 통합 지원·장애 검증, Webhook(범위 재논의) | Secret Detector 통합, Reliability 보완 |
| 11~12주 | 공통 기능 회귀·격리 검증, 포털·배포 통합 | 탐지·보안 통합 검증, 검사·장애 상황 검증 |
| 13~16주 | 지연·결함 대응, 베타 공개·피드백 조율 | 보안 재검증, 지연·결함 대응 |

일정과 공수는 초기 추정이며 보장 일정이 아니다. 4명 기준이던 계획을 두 명으로 줄였으므로 **범위가 넘칠 가능성이 크다**. 매 2주 실제 투입 시간으로 잔여 공수를 다시 추정하고, 넘치는 모듈(Webhook, Reliability 등)은 뒤로 미루거나 줄인다.

## 4. 리뷰 짝 (교차 리뷰)

| 짝 | 이유 |
|---|---|
| **@sm-k-dev ↔ @sanghui4542-ship-it** | 두 사람이 모든 PR을 서로 리뷰한다. 작성자 본인의 승인은 인정되지 않으므로, 한 사람이 올린 PR은 다른 사람이 승인해야 병합된다. |

- 인증·권한·고객 격리·키 처리를 바꾸는 PR은 일반 리뷰에 더해 @sanghui4542-ship-it의 확인을 받는다. 공통 구조·요청 제한·포털·배포를 바꾸는 PR은 @sm-k-dev의 확인을 받는다.
- 이 짝은 `.github/CODEOWNERS`에 반영되어 있고, PR을 올리면 상대방이 자동으로 리뷰어로 지정된다.
- 한 사람이 자리를 비우면 병합이 멈춘다. 급할 때의 대응(예: 임시 우회 권한)은 팀에서 정해 둔다.

## 5. 코드 영역별 담당 (CODEOWNERS 요약)

| 영역 | 주 담당 | 교차 리뷰 |
|---|---|---|
| 기본값(그 외 모든 파일) | @sm-k-dev | @sanghui4542-ship-it |
| 공통 구조: `common/web`, `common/audit`, 공통 설정, `pom.xml` | @sm-k-dev | @sanghui4542-ship-it |
| 요청 제한: `common/security/RateLimiter` | @sm-k-dev | @sanghui4542-ship-it |
| SentinelOps: `sentinel`, `SentinelController` | @sm-k-dev | @sanghui4542-ship-it |
| 포털·화면·배포·CI: `webapp`, `web`, `.github` | @sm-k-dev | @sanghui4542-ship-it |
| 인증·권한: `apikey`, `common/security`, `config/SecurityConfig` | @sanghui4542-ship-it | @sm-k-dev |
| 고객·격리: `account`, `common/tenant`, `db` | @sanghui4542-ship-it | @sm-k-dev |
| 모듈: `common/ssrf`, Domain·Reliability·Secret 컨트롤러 | @sanghui4542-ship-it | @sm-k-dev |

정확한 규칙과 우선순위는 `.github/CODEOWNERS`가 기준이다. 모든 경로를 2명으로 두는 이유는, 담당이 혼자면 작성자 본인의 승인이 인정되지 않아 병합이 막히기 때문이다.

## 6. 합의 상태

| 안건 | 상태 | 비고 |
|---|---|---|
| 역할(A·C)과 GitHub 아이디 연결 | 협의 중 | 이 문서로 기록 |
| B·D 이탈과 업무 이관 (B→C, D→A) | 협의 중 | 이 문서로 기록 |
| 첫 3주 공통 기능 배분 | 협의 중 | 실제 투입 시간 확인 후 확정 |
| 3주 이후 모듈 범위 (Webhook·Reliability 등) | 재검토 | 두 명 기준으로 범위 재조정 필요 |
| 리뷰 짝(@sm-k-dev ↔ @sanghui4542-ship-it) | 협의 중 | 4주차 재검토 |

상태 값은 팀 문서와 같다: 미논의 / 협의 중 / 합의 완료 / 재검토. 합의가 끝나면 날짜와 참여자를 함께 남긴다.
