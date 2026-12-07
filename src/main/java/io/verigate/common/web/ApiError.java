package io.verigate.common.web;

import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;

/** Error body for /v1/** (Stage 2 replaces this with RFC 9457 ProblemDetail). */
public record ApiError(int status, String error, String message, String path, OffsetDateTime timestamp) {

    public static ApiError of(HttpStatus status, String code, String message, String path) {
        return new ApiError(status.value(), code, message, path, OffsetDateTime.now());
    }
}
