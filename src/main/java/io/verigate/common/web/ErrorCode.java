package io.verigate.common.web;

import org.springframework.http.HttpStatus;

/**
 * 모든 API 오류 코드의 목록. 새 오류 코드는 반드시 여기에만 추가한다 (문자열 코드를 코드 곳곳에 직접 쓰지 않는다).
 *
 * <p>응답 JSON의 {@code error} 필드 값이 {@link #code()}이고, 기본 HTTP 상태는 {@link #status()}다.
 * 같은 코드는 가능한 한 같은 HTTP 상태를 쓴다 (예외: {@link #KEY_REVOKED}, 아래 주석 참고).
 * 전체 표와 규칙은 {@code docs/API_CONTRACT.md}.
 */
public enum ErrorCode {

    // ── 인증·권한 (보안 필터에서도 사용) ──
    MISSING_API_KEY(HttpStatus.UNAUTHORIZED, "X-API-Key 헤더가 필요합니다."),
    INVALID_API_KEY(HttpStatus.UNAUTHORIZED, "등록되지 않은 API Key입니다."),
    /** 호출 시에는 401, 이미 폐기된 키를 로테이션하려 할 때는 409로 쓰인다 (기존 동작 유지, 계약 문서에 기록). */
    KEY_REVOKED(HttpStatus.UNAUTHORIZED, "폐기된 API Key입니다."),
    KEY_EXPIRED(HttpStatus.UNAUTHORIZED, "만료된 API Key입니다."),
    TENANT_SUSPENDED(HttpStatus.FORBIDDEN, "정지된 테넌트입니다."),
    INSUFFICIENT_SCOPE(HttpStatus.FORBIDDEN, "이 API Key에는 해당 모듈 스코프가 없습니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다."),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "호출 한도를 초과했습니다."),

    // ── 요청 오류 ──
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
    MALFORMED_JSON(HttpStatus.BAD_REQUEST, "요청 본문 JSON을 해석할 수 없습니다."),
    MISSING_PARAMETER(HttpStatus.BAD_REQUEST, "필수 요청 파라미터가 없습니다."),
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST, "요청 파라미터의 형식이 올바르지 않습니다."),
    INVALID_URL(HttpStatus.BAD_REQUEST, "URL 형식이 올바르지 않습니다."),
    SSRF_TARGET_BLOCKED(HttpStatus.UNPROCESSABLE_ENTITY, "허용되지 않는 대상입니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 경로를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "허용되지 않는 HTTP 메서드입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 Content-Type입니다."),
    NOT_ACCEPTABLE(HttpStatus.NOT_ACCEPTABLE, "요청한 응답 형식(Accept)을 제공할 수 없습니다."),

    // ── 업무 오류 ──
    KEY_NOT_FOUND(HttpStatus.NOT_FOUND, "API Key를 찾을 수 없습니다."),
    EMAIL_TAKEN(HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
    ORG_TAKEN(HttpStatus.CONFLICT, "이미 사용 중인 조직 이름입니다."),

    // ── 서버 오류 ──
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    /** 응답 JSON {@code error} 필드에 들어가는 안정적인 코드 문자열. 이름을 바꾸면 클라이언트가 깨진다. */
    public String code() {
        return name();
    }

    public HttpStatus status() {
        return status;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
