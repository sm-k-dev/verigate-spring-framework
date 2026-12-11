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

    public ApiKeyAuthenticationFilter(ApiKeyService apiKeyService, RateLimiter rateLimiter, ApiErrorWriter errorWriter) {
        this.apiKeyService = apiKeyService;
        this.rateLimiter = rateLimiter;
        this.errorWriter = errorWriter;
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
        if (key.getExpiresAt() != null && key.getExpiresAt().isBefore(LocalDate.now())) {
            errorWriter.write(request, response, ErrorCode.KEY_EXPIRED, "만료된 API Key입니다.");
            return;
        }
        if (!"ACTIVE".equals(key.getTenantStatus())) {
            errorWriter.write(request, response, ErrorCode.TENANT_SUSPENDED, "정지된 테넌트입니다.");
            return;
        }
        long retryAfter = rateLimiter.tryAcquire(key.getId(), key.getRatePerMinute());
        if (retryAfter > 0) {
            response.setHeader("Retry-After", String.valueOf(retryAfter));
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
