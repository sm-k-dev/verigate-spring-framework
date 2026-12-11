package io.verigate.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * /v1/** 와 /portal/api/** 의 오류 응답 본문 (Stage 2는 RFC 9457 ProblemDetail로 대체).
 *
 * @param error  {@link ErrorCode#code()} 값
 * @param requestId 요청 추적 번호 ({@link RequestIdFilter}). 응답 헤더 X-Request-Id와 같은 값. 없으면 생략.
 * @param errors 필드별 검증 오류. 없으면 JSON에서 생략된다 (기존 응답은 그대로).
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(int status, String error, String message, String path, OffsetDateTime timestamp,
                       String requestId, List<FieldViolation> errors) {

    /** 검증에 실패한 필드 하나. */
    public record FieldViolation(String field, String message) {
    }

    public static ApiError of(ErrorCode code, String message, String path) {
        return of(code.status(), code, message, path, List.of());
    }

    public static ApiError of(HttpStatus status, ErrorCode code, String message, String path, List<FieldViolation> errors) {
        return new ApiError(status.value(), code.code(), message, path, OffsetDateTime.now(),
                MDC.get(RequestIdFilter.MDC_KEY), errors);
    }
}
