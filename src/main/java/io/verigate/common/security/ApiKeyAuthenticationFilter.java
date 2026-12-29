package io.verigate.common.security;

import io.verigate.apikey.ApiKey;
import io.verigate.apikey.ApiKeyService;
import io.verigate.common.web.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;

/**
 * {@code X-API-Key} authentication for /v1/**.
 * The raw key is hashed (SHA-256) and looked up by hash — the database never sees or stores the raw key.
 */
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-API-Key";

    private final ApiKeyService apiKeyService;
    private final RateLimiter rateLimiter;
    private final ApiErrorWriter errorWriter;
    private final Clock clock;

    public ApiKeyAuthenticationFilter(ApiKeyService apiKeyService, RateLimiter rateLimiter, ApiErrorWriter errorWriter, Clock clock) {
        this.apiKeyService = apiKeyService;
        this.rateLimiter = rateLimiter;
        this.errorWriter = errorWriter;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String rawKey = request.getHeader(HEADER);
        if (rawKey == null || rawKey.isBlank()) {
            chain.doFilter(request, response); // → entry point → 401 MISSING_API_KEY
            return;
        }

        ApiKey key = apiKeyService.findByRawKey(rawKey.trim());
        if (key == null) {
            errorWriter.write(request, response, ErrorCode.INVALID_API_KEY, "등록되지 않은 API Key입니다.");
            return;
        }
        if ("REVOKED".equals(key.getStatus())) {
            errorWriter.write(request, response, ErrorCode.KEY_REVOKED, "폐기된 API Key입니다.");
            return;
        }
        if (key.getExpiresAt() != null && key.getExpiresAt().isBefore(LocalDate.now(clock))) {
            errorWriter.write(request, response, ErrorCode.KEY_EXPIRED, "만료된 API Key입니다.");
            return;
        }
        if (!"ACTIVE".equals(key.getTenantStatus())) {
            errorWriter.write(request, response, ErrorCode.TENANT_SUSPENDED, "정지된 테넌트입니다.");
            return;
        }
        RateLimiter.Decision rate = rateLimiter.tryAcquire(key.getId(), key.getRatePerMinute());
        // 통과·거절 모두 한도 정보를 알려 줘서, 클라이언트가 429를 맞기 전에 속도를 조절할 수 있게 한다.
        response.setHeader("X-RateLimit-Limit", String.valueOf(rate.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(rate.remaining()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(rate.resetSeconds()));
        if (!rate.allowed()) {
            response.setHeader("Retry-After", String.valueOf(rate.resetSeconds()));
            errorWriter.write(request, response, ErrorCode.RATE_LIMITED,
                    "분당 호출 한도(" + key.getRatePerMinute() + " req/m)를 초과했습니다.");
            return;
        }

        apiKeyService.touch(key.getId());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new ApiKeyAuthenticationToken(
                new ApiKeyPrincipal(key.getId(), key.getName(), key.getTenantId(), key.scopeSet())));
        SecurityContextHolder.setContext(context);
        chain.doFilter(request, response);
    }
}
