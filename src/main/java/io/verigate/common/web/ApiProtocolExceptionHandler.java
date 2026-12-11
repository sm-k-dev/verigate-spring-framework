package io.verigate.common.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 컨트롤러에 도달하지 못한 요청의 오류(없는 경로 404, 허용 안 되는 메서드 405, 지원 안 하는 Content-Type 415,
 * 받을 수 없는 Accept 406)를 API 경로({@code /v1/**}, {@code /portal/api/**})에서만 같은 JSON 형식으로 내린다.
 *
 * <p>{@link ApiExceptionHandler}는 {@code @RestController}에서 난 예외에만 적용되어 이 오류들을 못 잡는다
 * (처리할 컨트롤러가 아직 정해지기 전이라서). 그래서 선택 조건이 없는 별도 어드바이스로 둔다.
 * JSP 화면 경로의 오류는 건드리지 않고 기존 방식(오류 페이지)에 맡긴다.
 */
@ControllerAdvice
public class ApiProtocolExceptionHandler {

    @ExceptionHandler({
            HttpRequestMethodNotSupportedException.class,
            HttpMediaTypeNotSupportedException.class,
            HttpMediaTypeNotAcceptableException.class,
            NoHandlerFoundException.class,
            NoResourceFoundException.class
    })
    ResponseEntity<ApiError> handle(ServletException e, HttpServletRequest req) throws ServletException {
        if (!isApiPath(req)) {
            throw e; // 화면 경로: 이 어드바이스가 처리하지 않고 Spring 기본 처리로 넘긴다
        }
        ErrorCode code;
        String message;
        if (e instanceof HttpRequestMethodNotSupportedException) {
            code = ErrorCode.METHOD_NOT_ALLOWED;
            message = "이 경로는 " + req.getMethod() + " 메서드를 지원하지 않습니다.";
        } else if (e instanceof HttpMediaTypeNotSupportedException) {
            code = ErrorCode.UNSUPPORTED_MEDIA_TYPE;
            message = "지원하지 않는 Content-Type입니다. application/json으로 보내 주세요.";
        } else if (e instanceof HttpMediaTypeNotAcceptableException) {
            code = ErrorCode.NOT_ACCEPTABLE;
            message = code.defaultMessage();
        } else {
            code = ErrorCode.NOT_FOUND;
            message = code.defaultMessage();
        }
        // 405의 Allow, 415의 Accept 같은 표준 응답 헤더를 그대로 살린다
        HttpHeaders headers = e instanceof ErrorResponse er ? er.getHeaders() : HttpHeaders.EMPTY;
        return ResponseEntity.status(code.status()).headers(headers)
                .body(ApiError.of(code, message, req.getRequestURI()));
    }

    private static boolean isApiPath(HttpServletRequest req) {
        String path = req.getRequestURI().substring(req.getContextPath().length());
        return path.startsWith("/v1/") || path.startsWith("/portal/api/");
    }
}
