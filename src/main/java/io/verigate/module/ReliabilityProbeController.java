package io.verigate.module;

import io.verigate.common.ssrf.SsrfGuard;
import io.verigate.common.web.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module 2 — API Reliability probe.
 * Stage 1: JDK HttpClient + an explicit SsrfGuard call before the request.
 * Stage 2 moves the check into a RestClient ClientHttpRequestInterceptor so no caller can forget it.
 */
@RestController
public class ReliabilityProbeController {

    public record ProbeRequest(@NotBlank String url) {
    }

    private final SsrfGuard ssrfGuard;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER) // a redirect could point at 169.254.169.254
            .build();

    public ReliabilityProbeController(SsrfGuard ssrfGuard) {
        this.ssrfGuard = ssrfGuard;
    }

    @PostMapping("/v1/reliability/probe")
    @PreAuthorize("hasAuthority('SCOPE_reliability:probe')")
    public Map<String, Object> probe(@Valid @RequestBody ProbeRequest req) throws InterruptedException {
        URI uri;
        try {
            uri = URI.create(req.url().trim());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_URL", "URL 형식이 올바르지 않습니다.");
        }
        ssrfGuard.resolveUrl(uri); // NOTE: HttpClient resolves again → small DNS-rebinding window remains

        long start = System.nanoTime();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("url", uri.toString());
        try {
            HttpResponse<Void> res = httpClient.send(
                    HttpRequest.newBuilder(uri).method("HEAD", HttpRequest.BodyPublishers.noBody())
                            .timeout(Duration.ofSeconds(5)).header("User-Agent", "verigate-probe/1.0").build(),
                    HttpResponse.BodyHandlers.discarding());
            body.put("reachable", true);
            body.put("httpStatus", res.statusCode());
        } catch (java.io.IOException e) {
            body.put("reachable", false);
            body.put("error", e.getClass().getSimpleName());
        }
        body.put("latencyMs", Duration.ofNanos(System.nanoTime() - start).toMillis());
        return body;
    }
}
