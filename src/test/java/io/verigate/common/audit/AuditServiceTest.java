package io.verigate.common.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.verigate.config.RootConfig;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** 감사 기록이 결과·requestId·IP를 남기고, 비밀값을 가리고, 조직별로 분리되어 조회되는지 확인한다. */
@SpringJUnitWebConfig
@ContextConfiguration(classes = RootConfig.class)
class AuditServiceTest {

    @Autowired
    AuditService audit;

    @AfterEach
    void cleanUp() {
        MDC.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    private static String newTenant() {
        return "ten_t" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void recordsResultRequestIdAndIpDuringRequest() {
        String tenant = newTenant();
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("203.0.113.7");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        MDC.put("requestId", "req-123");

        audit.record(tenant, "a@acme.kr", AuditAction.ISSUE_API_KEY, "vg_live_98a1 (prod)");

        AuditEntry e = audit.recent(tenant, 10).get(0);
        assertEquals("ISSUE_API_KEY", e.action());
        assertEquals("SUCCESS", e.result());
        assertEquals("req-123", e.requestId());
        assertEquals("203.0.113.7", e.ip());
    }

    @Test
    void failureIsRecordedAndOutsideRequestHasNoIp() {
        String tenant = newTenant();
        RequestContextHolder.resetRequestAttributes(); // 웹 테스트가 심어 둔 가짜 요청을 지워 "요청 밖" 상황을 만든다
        audit.record(tenant, "a@acme.kr", AuditAction.ROTATE_API_KEY, AuditResult.FAILURE, "vg_live_98a1");

        AuditEntry e = audit.recent(tenant, 10).get(0);
        assertEquals("FAILURE", e.result());
        assertNull(e.ip());
        assertNull(e.requestId());
    }

    @Test
    void rawApiKeyInTargetIsMasked() {
        String tenant = newTenant();
        String raw = "vg_live_c6d6a1b2c3d4e5f60718293a4b5c6d7e8f90";
        audit.record(tenant, "a@acme.kr", AuditAction.ROTATE_API_KEY, "old -> " + raw);

        String target = audit.recent(tenant, 10).get(0).target();
        assertFalse(target.contains(raw));
        assertTrue(target.contains("vg_live_c6d6"));
    }

    @Test
    void redactCutsLongTargetsAndKeepsNull() {
        assertEquals(AuditService.MAX_TARGET, AuditService.redact("x".repeat(1000)).length());
        assertNull(AuditService.redact(null));
        assertEquals("vg_live_98a1 (prod)", AuditService.redact("vg_live_98a1 (prod)")); // 짧은 접두사는 그대로
    }

    @Test
    void recentIsNewestFirstLimitedAndPerTenant() {
        String a = newTenant();
        String b = newTenant();
        audit.record(a, "x", AuditAction.SIGNUP, "one");
        audit.record(a, "x", AuditAction.ISSUE_API_KEY, "two");
        audit.record(b, "y", AuditAction.SIGNUP, "other-tenant");

        List<AuditEntry> list = audit.recent(a, 1);
        assertEquals(1, list.size());
        assertEquals("two", list.get(0).target());
        assertEquals(2, audit.recent(a, 50).size()); // 다른 조직 기록은 섞이지 않는다
    }
}
