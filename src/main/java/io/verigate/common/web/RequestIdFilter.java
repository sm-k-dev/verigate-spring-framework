package io.verigate.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 요청마다 추적 번호(requestId)를 정해 로그(MDC)와 응답 헤더 {@code X-Request-Id}에 싣는다.
 * 오류 응답 본문의 {@code requestId}도 같은 값이라, 고객이 번호만 알려주면 서버 로그에서 바로 찾을 수 있다.
 *
 * <p>web.xml에서 가장 앞 필터로 등록한다 (보안 필터에서 나는 오류에도 번호가 붙어야 하므로).
 * 클라이언트가 보낸 {@code X-Request-Id}는 안전한 문자(영문·숫자·._-, 64자 이하)일 때만 그대로 쓰고,
 * 그 외에는 새로 만든다 (로그 위조·주입 방지).
 */
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String incoming = request.getHeader(HEADER);
        String id = incoming != null && SAFE.matcher(incoming).matches() ? incoming : UUID.randomUUID().toString();
        MDC.put(MDC_KEY, id);
        response.setHeader(HEADER, id);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
