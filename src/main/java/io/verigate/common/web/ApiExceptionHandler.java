package io.verigate.common.web;

import io.verigate.common.ssrf.SsrfBlockedException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST 컨트롤러(/v1/** 와 /portal/api/**)의 JSON 오류 응답.
 *
 * <p>주의: 이 어드바이스는 {@code @RestController}에서 난 예외에만 적용된다. 컨트롤러까지 가지 못한 오류
 * (없는 경로 404, 허용되지 않는 메서드 405)는 {@link ApiProtocolExceptionHandler}가 맡는다.
 * 보안 필터 단계의 오류는 {@code ApiErrorWriter}가 같은 {@link ErrorCode}로 쓴다.
 */
@RestControllerAdvice(annotations = org.springframework.web.bind.annotation.RestController.class)
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ApiProtocolExceptionHandler protocol = new ApiProtocolExceptionHandler();

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApi(ApiException e, HttpServletRequest req) {
        return ResponseEntity.status(e.getStatus())
                .body(ApiError.of(e.getStatus(), e.getErrorCode(), e.getMessage(), req.getRequestURI(), List.of()));
    }

    @ExceptionHandler(SsrfBlockedException.class)
    ResponseEntity<ApiError> handleSsrf(SsrfBlockedException e, HttpServletRequest req) {
        return body(ErrorCode.SSRF_TARGET_BLOCKED, e.getMessage(), req);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> handleDenied(AccessDeniedException e, HttpServletRequest req) {
        boolean api = req.getRequestURI().startsWith(req.getContextPath() + "/v1/");
        ErrorCode code = api ? ErrorCode.INSUFFICIENT_SCOPE : ErrorCode.FORBIDDEN;
        return body(code, code.defaultMessage(), req);
    }

    /** {@code @Valid @RequestBody}가 실패했을 때. message는 한 줄 요약(기존 형식), errors는 필드별 목록. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException e, HttpServletRequest req) {
        List<ApiError.FieldViolation> violations = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ApiError.FieldViolation(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return validationFailed(violations, req);
    }

    /** {@code @RequestParam}·{@code @PathVariable}에 붙인 제약(@Min 등)이 실패했을 때 (Spring 6.1+ 기본 메서드 검증). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ApiError> handleMethodValidation(HandlerMethodValidationException e, HttpServletRequest req) {
        List<ApiError.FieldViolation> violations = e.getParameterValidationResults().stream()
                .flatMap(result -> {
                    String name = result.getMethodParameter().getParameterName();
                    return result.getResolvableErrors().stream()
                            .map(err -> new ApiError.FieldViolation(name, err.getDefaultMessage()));
                })
                .toList();
        return validationFailed(violations, req);
    }

    /** {@code @Validated} 서비스·컨트롤러의 제약 위반. */
    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiError> handleConstraint(ConstraintViolationException e, HttpServletRequest req) {
        List<ApiError.FieldViolation> violations = e.getConstraintViolations().stream()
                .map(v -> new ApiError.FieldViolation(lastNode(v.getPropertyPath().toString()), v.getMessage()))
                .toList();
        return validationFailed(violations, req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException e, HttpServletRequest req) {
        return body(ErrorCode.MALFORMED_JSON, ErrorCode.MALFORMED_JSON.defaultMessage(), req);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ApiError> handleMissingParam(MissingServletRequestParameterException e, HttpServletRequest req) {
        return body(ErrorCode.MISSING_PARAMETER, "필수 파라미터 '" + e.getParameterName() + "'이(가) 없습니다.", req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return body(ErrorCode.INVALID_PARAMETER, "파라미터 '" + e.getName() + "'의 형식이 올바르지 않습니다.", req);
    }

    /**
     * 컨트롤러 인자를 만들다 난 표준 4xx(415 Content-Type, 406 Accept 등). 아래 안전망(Exception)이 이걸 500으로
     * 바꿔버리지 않도록 같은 처리를 여기서도 한다. 로직은 {@link ApiProtocolExceptionHandler}와 공유한다.
     */
    @ExceptionHandler({
            HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class,
            NoHandlerFoundException.class,
            NoResourceFoundException.class
    })
    ResponseEntity<ApiError> handleProtocol(ServletException e, HttpServletRequest req) throws ServletException {
        return protocol.handle(e, req);
    }

    /** 예상하지 못한 오류. 예외 메시지는 응답에 싣지 않고(내부 정보 노출 방지) 로그에만 남긴다. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e, HttpServletRequest req) {
        log.error("Unhandled error on {}", req.getRequestURI(), e);
        return body(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.defaultMessage(), req);
    }

    private ResponseEntity<ApiError> validationFailed(List<ApiError.FieldViolation> violations, HttpServletRequest req) {
        String summary = violations.stream()
                .map(v -> v.field() + ": " + v.message())
                .collect(Collectors.joining(", "));
        ErrorCode code = ErrorCode.VALIDATION_FAILED;
        return ResponseEntity.status(code.status())
                .body(ApiError.of(code.status(), code, summary.isEmpty() ? code.defaultMessage() : summary,
                        req.getRequestURI(), violations));
    }

    private ResponseEntity<ApiError> body(ErrorCode code, String message, HttpServletRequest req) {
        return ResponseEntity.status(code.status()).body(ApiError.of(code, message, req.getRequestURI()));
    }

    /** "scan.request.content" 같은 경로에서 마지막 이름만 취한다. */
    private static String lastNode(String propertyPath) {
        int dot = propertyPath.lastIndexOf('.');
        return dot < 0 ? propertyPath : propertyPath.substring(dot + 1);
    }
}
