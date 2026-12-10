package io.verigate.common.web;

import org.springframework.http.HttpStatus;

/** 업무 오류. HTTP 상태와 안정적인 오류 코드({@link ErrorCode})를 가진다. */
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;
    private final HttpStatus status;

    /** 상태는 {@link ErrorCode#status()}의 기본값을 쓴다. */
    public ApiException(ErrorCode errorCode, String message) {
        this(errorCode, errorCode.status(), message);
    }

    /** 기본 상태와 다른 상태가 꼭 필요할 때만 쓴다 (예외 사례는 계약 문서에 기록). */
    public ApiException(ErrorCode errorCode, HttpStatus status, String message) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return errorCode.code();
    }
}
