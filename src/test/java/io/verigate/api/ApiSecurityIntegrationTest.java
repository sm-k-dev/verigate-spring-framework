package io.verigate.api;

import io.verigate.common.audit.AuditEntry;
import io.verigate.common.audit.AuditService;
import io.verigate.common.security.VerigateUser;
import io.verigate.config.RootConfig;
import io.verigate.config.WebMvcConfig;
import io.verigate.apikey.ApiKeyService;
import io.verigate.sentinel.SentinelService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ContextHierarchy;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.transaction.annotation.Transactional;
import org.mybatis.spring.SqlSessionTemplate;
import org.apache.ibatis.session.SqlSessionFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import com.jayway.jsonpath.JsonPath;

import javax.sql.DataSource;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Boots the same root + servlet context hierarchy that web.xml builds, with the real filter chain. */
@SpringJUnitWebConfig
@ContextHierarchy({
        @ContextConfiguration(classes = {RootConfig.class, ApiSecurityIntegrationTest.FixedClockConfig.class}),
        @ContextConfiguration(classes = WebMvcConfig.class)
})
class ApiSecurityIntegrationTest {

    private static final String DEMO_KEY = "vg_test_localdemo_0000000000000000";
    private static final String CI_KEY = DEMO_KEY + "_ci"; // secret:scan + domain:inspect only
    private static final String RULE_EVENT = "SSRF_ATTEMPT";

    // 자정을 지나도 테스트 데이터와 인증 필터가 같은 날짜를 기준으로 판단한다.
    private static final LocalDate TEST_TODAY = LocalDate.of(2026, 12, 16);

    @Configuration
    static class FixedClockConfig {

        @Bean
        @Primary
        public Clock fixedClock() {
            ZoneId zone = ZoneId.of("Asia/Seoul");
            return Clock.fixed(TEST_TODAY.atStartOfDay(zone).toInstant(), zone);
        }
    }

    @Autowired
    WebApplicationContext wac;
    @Autowired
    @Qualifier("springSecurityFilterChain")
    Filter springSecurityFilterChain;
    @Autowired
    @Qualifier("tenantContextFilter")
    Filter tenantContextFilter;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(wac)
                .addFilters(springSecurityFilterChain, tenantContextFilter)
                .build();
    }

    private static RequestPostProcessor orgAdmin() {
        VerigateUser user = new VerigateUser(1, "jihoon.seo@acme-fintech.kr", null, "서지훈", "Lead",
                "ORG_ADMIN", "ten_9f8a2c4e", "acme-fintech-kr", "PRO", true);
        return authentication(UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities()));
    }

    @Test
    @Transactional
    void keyListOnlyShowsCurrentTenantKeys(@Autowired ApiKeyService keys) throws Exception {
        //1. A회사에 키를 발급하고, 발급된 키의 번호를 기억한다.
        long companyAKeyId = keys.issue(
                "ten_9f8a2c4e", "test", "company-a", "test",
                60, List.of("secret:scan")
        ).key().id();

        //2. B회사에도 키를 발급하고, 그 키의 번호를 기억한다.
        long companyBKeyId = keys.issue(
                "ten_00000001", "test", "company-b", "test",
                60, List.of("secret:scan")
        ).key().id();

        //3.  A회사 관리자로 키 목록을 열어서 두 키가 어떻게 보이는지 확인한다.
        mvc.perform(get("/portal/api/keys").with(orgAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + companyAKeyId + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + companyBKeyId + ")]").isEmpty());
    }

    @Test
    @Transactional
    void cannotRevokeOtherTenantKey(@Autowired ApiKeyService keys) throws Exception {
        //1. B회사에 API Key를 발급한다.
        var companyBKey = keys.issue(
                "ten_00000001", "test", "company-b", "test",
                60, List.of("secret:scan")
        );

        //2. B회사의 키 번호와 원본 키를 저장한다.
        long companyBKeyId = companyBKey.key().id();
        String rawKey = companyBKey.rawKey();

        //3. A회사 관리자가 B회사의 API Key 폐기를 시도한다.
        mvc.perform(post("/portal/api/keys/{id}/revoke", companyBKeyId)
                        .with(orgAdmin())
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("KEY_NOT_FOUND"));

        //4. B회사의 기존 API Key가 여전히 정상 작동하는지 확인한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));
    }

    @Test
    @Transactional
    void cannotRotateOtherTenantKey(@Autowired ApiKeyService keys) throws Exception {
        //1. B회사에 API Key를 발급한다.
        var companyBKey = keys.issue(
                "ten_00000001", "test", "company-b", "test",
                60, List.of("secret:scan")
        );

        //2. B회사의 키 번호와 원본 키를 저장한다.
        long companyBKeyId = companyBKey.key().id();
        String rawKey = companyBKey.rawKey();

        //3. A회사 관리자가 B회사의 API Key 로테이션을 시도한다.
        mvc.perform(post("/portal/api/keys/{id}/rotate", companyBKeyId)
                        .with(orgAdmin())
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("KEY_NOT_FOUND"));

        //4. B회사의 기존 API Key가 교체되지 않았는지 확인한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));
    }

    @Test
    @Transactional
    void cannotRotateRevokedKey(@Autowired ApiKeyService keys) throws Exception {
        //1. A회사에 API Key를 발급한다.
        long companyAKeyId = keys.issue(
                "ten_9f8a2c4e", "test", "company-a", "test",
                60, List.of("secret:scan")
        ).key().id();

        //2. A회사 관리자가 자신의 API Key를 폐기한다.
        mvc.perform(post("/portal/api/keys/{id}/revoke", companyAKeyId)
                        .with(orgAdmin())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));

        //3. 이미 폐기된 API Key의 로테이션을 시도한다.
        mvc.perform(post("/portal/api/keys/{id}/rotate", companyAKeyId)
                        .with(orgAdmin())
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("KEY_REVOKED"));
    }

    @Test
    @Transactional
    void rateLimitHeadersAndRetryAfterOn429(@Autowired ApiKeyService keys) throws Exception {
        // given: 분당 1회만 허용하는 새 키 (새 키라 다른 테스트의 호출 횟수와 섞이지 않는다)
        String rawKey = keys.issue("ten_9f8a2c4e", "test", "rate-limit-it", "test",
                1, List.of("secret:scan")).rawKey();

        // when: 첫 호출 → then: 통과하고 남은 횟수 0을 알려 준다
        mvc.perform(post("/v1/secret/scan").header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-RateLimit-Limit", "1"))
                .andExpect(header().string("X-RateLimit-Remaining", "0"))
                .andExpect(header().exists("X-RateLimit-Reset"))
                .andExpect(header().doesNotExist("Retry-After"));

        // when: 같은 분 안의 두 번째 호출 → then: 429 + 언제 다시 해도 되는지 알려 준다
        // (분 경계에 걸려 창이 바뀌면 통과할 수 있지만, 한 테스트 안의 두 호출 사이라 사실상 일어나지 않는다)
        mvc.perform(post("/v1/secret/scan").header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"clean\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("RATE_LIMITED"))
                .andExpect(header().string("X-RateLimit-Remaining", "0"))
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void v1WithoutKeyIs401() throws Exception {
        mvc.perform(post("/v1/secret/scan").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("MISSING_API_KEY"));
    }

    @Test
    void v1WithUnknownKeyIs401() throws Exception {
        mvc.perform(post("/v1/secret/scan").header("X-API-Key", "vg_live_nope")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_API_KEY"));
    }

    @Test
    void secretScanFindsAwsKey() throws Exception {
        mvc.perform(post("/v1/secret/scan").header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"aws_key = AKIAIOSFODNN7EXAMPLE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(true))
                .andExpect(jsonPath("$.findings[0].type").value("AWS_ACCESS_KEY"));
    }

    @Test
    void secretScanFullyMasksGenericPassword() throws Exception {
        // 1. 테스트용 일반 비밀번호를 포함한 문자열을 준비한다.
        String password = "Example1234";

        // 2. 민감정보 탐지 API를 호출하고 일반 비밀번호의 전체 마스킹을 확인한다.
        String body = mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"password=" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(true))
                .andExpect(jsonPath("$.stored").value(false))
                .andExpect(jsonPath("$.findings", hasSize(1)))
                .andExpect(jsonPath("$.findings[0].type").value("GENERIC_PASSWORD"))
                .andExpect(jsonPath("$.findings[0].line").value(1))
                .andExpect(jsonPath("$.findings[0].masked").value("****"))
                .andExpect(jsonPath("$.findings[0].severity").value("MEDIUM"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        // 3. 전체 응답에 비밀번호 원문이 포함되지 않았는지 확인한다.
        assertFalse(body.contains(password));
    }

    @Test
    void secretScanFullyMasksPasswordAliases() throws Exception {
        // 1. passwd와 대문자 SECRET 키워드가 포함된 문자열을 준비한다.
        String content = "passwd=Sample1234 SECRET:Example5678";

        // 2. 서로 다른 비밀번호 키워드가 모두 탐지되고 전체 마스킹되는지 확인한다.
        String body = mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(true))
                .andExpect(jsonPath("$.findings", hasSize(2)))
                .andExpect(jsonPath("$.findings[*].type",
                        containsInAnyOrder("GENERIC_PASSWORD", "GENERIC_PASSWORD")))
                .andExpect(jsonPath("$.findings[*].masked",
                        containsInAnyOrder("****", "****")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        // 3. 두 비밀번호의 원문이 모두 응답에 포함되지 않았는지 확인한다.
        assertFalse(body.contains("Sample1234"));
        assertFalse(body.contains("Example5678"));
    }

    @Test
    void secretScanKeepsAwsKeyPartiallyMasked() throws Exception {
        // 비밀번호와 겹치지 않는 AWS 예시 키는 기존 부분 마스킹 정책을 유지한다.
        String awsKey = "AKIAIOSFODNN7EXAMPLE";
        String body = mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"aws_key=" + awsKey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(true))
                .andExpect(jsonPath("$.findings", hasSize(1)))
                .andExpect(jsonPath("$.findings[0].type").value("AWS_ACCESS_KEY"))
                .andExpect(jsonPath("$.findings[0].masked").value("AKIA" + "*".repeat(14) + "LE"))
                .andExpect(jsonPath("$.findings[0].severity").value("CRITICAL"))
                .andReturn().getResponse().getContentAsString();

        assertFalse(body.contains(awsKey));
    }

    @Test
    void secretScanFullyMasksPasswordsAcrossMultipleLines() throws Exception {
        // 일반 텍스트가 있는 두 번째 줄은 건너뛰고 첫 번째와 세 번째 줄만 탐지한다.
        String body = mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"password=First1234\\nnormal text\\nsecret=Second5678\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(true))
                .andExpect(jsonPath("$.findings", hasSize(2)))
                .andExpect(jsonPath("$.findings[0].line").value(1))
                .andExpect(jsonPath("$.findings[0].masked").value("****"))
                .andExpect(jsonPath("$.findings[1].line").value(3))
                .andExpect(jsonPath("$.findings[1].masked").value("****"))
                .andReturn().getResponse().getContentAsString();

        assertFalse(body.contains("First1234"));
        assertFalse(body.contains("Second5678"));
    }

    @Test
    void secretScanFullyMasksOverlappingPasswordAndAwsKey() throws Exception {
        // 동일한 값이 비밀번호와 AWS 키로 동시에 탐지되는 경우를 재현한다.
        String awsKey = "AKIAIOSFODNN7EXAMPLE";
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"password=" + awsKey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(true))
                .andExpect(jsonPath("$.findings", hasSize(2)))
                .andExpect(jsonPath("$.findings[*].type",
                        containsInAnyOrder("GENERIC_PASSWORD", "AWS_ACCESS_KEY")))
                // 두 탐지 유형을 유지하되 어느 결과에서도 비밀번호 일부가 보이지 않아야 한다.
                .andExpect(jsonPath("$.findings[*].masked", containsInAnyOrder("****", "****")))
                .andExpect(content().string(not(containsString(awsKey))));
    }

    @Test
    void secretScanKeepsSeparateAwsKeyPartiallyMaskedOnPasswordLine() throws Exception {
        // 같은 줄에 있어도 비밀번호 범위 밖의 키에는 기존 부분 마스킹을 적용한다.
        String content = "aws_key=AKIAIOSFODNN7EXAMPLE password=Example1234";
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.findings", hasSize(2)))
                .andExpect(jsonPath("$.findings[?(@.type == 'AWS_ACCESS_KEY')].masked",
                        containsInAnyOrder("AKIA" + "*".repeat(14) + "LE")))
                .andExpect(jsonPath("$.findings[?(@.type == 'GENERIC_PASSWORD')].masked",
                        containsInAnyOrder("****")));
    }

    @Test
    void missingScopeIs403() throws Exception {
        mvc.perform(post("/v1/reliability/probe").header("X-API-Key", CI_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"url\":\"https://example.com\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("INSUFFICIENT_SCOPE"));
    }

    @Test
    void internalTargetIs422() throws Exception {
        mvc.perform(post("/v1/domain/inspect").header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"domain\":\"metadata.google.internal\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("SSRF_TARGET_BLOCKED"));
    }

    @Test
    void portalRequiresLogin() throws Exception {
        mvc.perform(get("/portal")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/auth/login"));
        mvc.perform(get("/portal/api/keys")).andExpect(status().isUnauthorized());
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("brand"));
    }

    @Test
    void portalProvidesServerTodayFromClock() throws Exception {
        //1. 로그인한 고객사 관리자로 포털 화면을 요청한다.
        mvc.perform(get("/portal").with(orgAdmin()))

                //2. 요청이 성공하고 포털 화면이 반환되는지 확인한다.
                .andExpect(status().isOk())
                .andExpect(view().name("portal"))

                //3. 고정 Clock의 날짜가 serverToday 문자열로 전달되는지 확인한다.
                .andExpect(model().attribute("serverToday", TEST_TODAY.toString()));
    }

    @Test
    void memberPageProvidesServerTodayFromClock() throws Exception {
        //1. 로그인한 고객사 관리자로 마이페이지 화면을 요청한다.
        mvc.perform(get("/member").with(orgAdmin()))

                //2. 요청이 성공하고 마이페이지 화면이 반환되는지 확인한다.
                .andExpect(status().isOk())
                .andExpect(view().name("member"))

                //3. 고정 Clock의 날짜가 serverToday 문자열로 전달되는지 확인한다.
                .andExpect(model().attribute("serverToday", TEST_TODAY.toString()));
    }

    @Test
    void adminRequiresPlatformOps() throws Exception {
        mvc.perform(get("/admin").with(orgAdmin())).andExpect(status().isForbidden());
    }

    @Test
    void issuedKeyWorksUntilRevoked() throws Exception {
        String body = mvc.perform(post("/portal/api/keys").with(orgAdmin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"it-key\",\"env\":\"live\",\"ratePerMinute\":60,\"scopes\":[\"secret:scan\"]}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String raw = JsonPath.read(body, "$.rawKey");
        Integer id = JsonPath.read(body, "$.key.id");

        mvc.perform(post("/v1/secret/scan").header("X-API-Key", raw)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.leaked").value(false));

        mvc.perform(post("/portal/api/keys/" + id + "/revoke").with(orgAdmin()).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REVOKED"));

        mvc.perform(post("/v1/secret/scan").header("X-API-Key", raw)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"clean\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("KEY_REVOKED"));
    }

    @Test
    @Transactional
    void suspendedTenantKeyIsRejected(@Autowired ApiKeyService keys,
                                      @Autowired DataSource dataSource) throws Exception {

        //1. A회사에 테스트용 API Key를 발급한다.
        var issuedKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "suspended-tenant-test",
                "test",
                60,
                List.of("secret:scan")
        );

        String rawKey = issuedKey.rawKey();

        //2. 고객사 정지 전에는  API 호출에 성공해야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));

        //3. A회사의 상태를 ACTIVE에서 SUSPENDED로 변경한다.
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        int updateRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "SUSPENDED",
                "ten_9f8a2c4e",
                "ACTIVE"
        );

        assertEquals(1, updateRows);

        //4. 고객사 정지 이후 기존 API Key로 호출하면 차단되어야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("TENANT_SUSPENDED"));
    }

    @Test
    @Transactional
    void suspendingOneTenantDoesNotAffectOtherTenant(
            @Autowired ApiKeyService keys,
            @Autowired DataSource dataSource) throws Exception {

        // 1. A회사에 테스트용 API Key를 발급한다.
        var companyAKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "company-a-suspension-test",
                "test",
                60,
                List.of("secret:scan")
        );

        // 2. B회사에 테스트용 API Key를 발급한다.
        var companyBKey = keys.issue(
                "ten_00000001",
                "test",
                "company-b-suspension-test",
                "test",
                60,
                List.of("secret:scan")
        );

        String companyARawKey = companyAKey.rawKey();
        String companyBRawKey = companyBKey.rawKey();

        // 3. A회사의 상태만 SUSPENDED로 변경한다.
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        int updatedRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "SUSPENDED",
                "ten_9f8a2c4e",
                "ACTIVE"
        );

        assertEquals(1, updatedRows);

        // 4. 정지된 A회사의 API Key는 인증이 차단되어야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", companyARawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("TENANT_SUSPENDED"));

        // 5. 정상 상태인 B회사의 API Key는 영향을 받지 않아야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", companyBRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));
    }

    @Test
    @Transactional
    void reactivatedTenantKeyWorksAgain(
            @Autowired ApiKeyService keys,
            @Autowired DataSource dataSource,
            @Autowired SqlSessionFactory sqlSessionFactory) throws Exception {

        // 1. A회사에 테스트용 API Key를 발급한다.
        var issuedKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "reactivated-tenant-test",
                "test",
                60,
                List.of("secret:scan")
        );

        String rawKey = issuedKey.rawKey();

        // 2. 고객사 정지 전에는 API 호출에 성공해야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        SqlSessionTemplate sqlSession = new SqlSessionTemplate(sqlSessionFactory);

        // 3. A회사의 상태를 SUSPENDED로 변경한다.
        int suspendedRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "SUSPENDED",
                "ten_9f8a2c4e",
                "ACTIVE"
        );

        assertEquals(1, suspendedRows);

        // 4. 정지된 고객사의 API 호출은 차단되어야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("TENANT_SUSPENDED"));

        // 5. A회사의 상태를 ACTIVE로 재활성화한다.
        int reactivatedRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "ACTIVE",
                "ten_9f8a2c4e",
                "SUSPENDED"
        );

        assertEquals(1, reactivatedRows);

        // 일반 요청과 달리 @Transactional 테스트의 MockMvc 요청들은 같은 MyBatis 세션을 공유한다.
        // JdbcTemplate으로 재활성화해도 1차 캐시에 정지 상태가 남으므로 테스트에서 직접 비운다.
        sqlSession.clearCache();

        // 6. 재활성화 이후 기존 API Key로 다시 인증에 성공해야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));
    }

    @Test
    @Transactional
    void reactivatingTenantDoesNotRestoreRevokedKey(
            @Autowired ApiKeyService keys,
            @Autowired DataSource dataSource,
            @Autowired SqlSessionFactory sqlSessionFactory) throws Exception {

        // 1. A회사에 테스트용 API Key를 발급한다.
        var issuedKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "reactivated-revoked-key-test",
                "test",
                60,
                List.of("secret:scan")
        );

        long keyId = issuedKey.key().id();
        String rawKey = issuedKey.rawKey();

        // 고객사 정지 상태를 확인하기 위한 별도의 정상 API Key를 발급한다.
        String activeRawKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "tenant-status-check-key",
                "test",
                60,
                List.of("secret:scan")
        ).rawKey();

        // 2. 발급한 API Key를 폐기한다.
        keys.revoke("ten_9f8a2c4e", "test", keyId);

        // 3. 폐기된 API Key의 인증 차단을 확인한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("KEY_REVOKED"));

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        SqlSessionTemplate sqlSession = new SqlSessionTemplate(sqlSessionFactory);

        // 4. A회사의 상태를 SUSPENDED로 변경한다.
        int suspendedRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "SUSPENDED",
                "ten_9f8a2c4e",
                "ACTIVE"
        );

        assertEquals(1, suspendedRows);

        // 5. 정상 API Key를 사용하여 고객사 정지 상태를 확인한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", activeRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("TENANT_SUSPENDED"));

        // 6. A회사의 상태를 ACTIVE로 재활성화한다.
        int reactivatedRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "ACTIVE",
                "ten_9f8a2c4e",
                "SUSPENDED"
        );

        assertEquals(1, reactivatedRows);

        // 정상 키로 정지 상태를 조회한 테스트 세션의 캐시를 비운다.
        sqlSession.clearCache();

        // 7. 재활성화 이후에도 폐기된 API Key는 차단되어야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("KEY_REVOKED"));

        // 8. 같은 고객사의 정상 API Key는 다시 인증에 성공해야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", activeRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void reactivatingTenantDoesNotRestoreExpiredKey(
            @Autowired ApiKeyService keys,
            @Autowired DataSource dataSource,
            @Autowired SqlSessionFactory sqlSessionFactory) throws Exception {

        // 1. A회사에 테스트용 API Key를 발급한다.
        var issuedKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "reactivated-expired-key-test",
                "test",
                60,
                List.of("secret:scan")
        );

        long keyId = issuedKey.key().id();
        String rawKey = issuedKey.rawKey();

        // 고객사 정지 상태를 확인하기 위한 별도의 정상 API Key를 발급한다.
        String activeRawKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "tenant-status-check-key",
                "test",
                60,
                List.of("secret:scan")
        ).rawKey();

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        SqlSessionTemplate sqlSession = new SqlSessionTemplate(sqlSessionFactory);

        // 2. 발급한 API Key의 만료일을 어제로 변경한다.
        int expiredRows = jdbcTemplate.update(
                "UPDATE api_key SET expires_at = ? WHERE tenant_id = ? AND id = ?",
                TEST_TODAY.minusDays(1),
                "ten_9f8a2c4e",
                keyId
        );

        assertEquals(1, expiredRows);

        // 3. 만료된 API Key의 인증 차단을 확인한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("KEY_EXPIRED"));

        // 4. A회사의 상태를 SUSPENDED로 변경한다.
        int suspendedRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "SUSPENDED",
                "ten_9f8a2c4e",
                "ACTIVE"
        );

        assertEquals(1, suspendedRows);

        // 5. 정상 API Key를 사용하여 고객사 정지 상태를 확인한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", activeRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("TENANT_SUSPENDED"));

        // 6. A회사의 상태를 ACTIVE로 재활성화한다.
        int reactivatedRows = jdbcTemplate.update(
                "UPDATE tenant SET status = ? WHERE id = ? AND status = ?",
                "ACTIVE",
                "ten_9f8a2c4e",
                "SUSPENDED"
        );

        assertEquals(1, reactivatedRows);

        // 정상 키로 정지 상태를 조회한 테스트 세션의 캐시를 비운다.
        sqlSession.clearCache();

        // 7. 재활성화 이후에도 만료된 API Key는 차단되어야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("KEY_EXPIRED"));

        // 8. 같은 고객사의 정상 API Key는 다시 인증에 성공해야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", activeRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void issuedKeyExpiresNinetyDaysAfterIssue(@Autowired ApiKeyService keys) {
        var issuedKey = keys.issue(
                "ten_9f8a2c4e", "test", "issue-expiration-test", "test", 60, List.of("secret:scan")
        );

        // 발급 후 DB에서 다시 읽은 만료일이 고정된 발급일로부터 90일 뒤인지 확인한다.
        assertEquals(TEST_TODAY.plusDays(90).toString(), issuedKey.key().expires());
    }

    @Test
    @Transactional
    void rotatedKeyExpiresNinetyDaysAfterRotation(@Autowired ApiKeyService keys,
                                                  @Autowired DataSource dataSource) {
        String tenantId = "ten_9f8a2c4e";
        var issued = keys.issue(tenantId, "test", "rotation-expiration-test", "test", 60, List.of("secret:scan"));
        long keyId = issued.key().id();

        // 발급과 로테이션이 같은 날이라 기존 만료일을 그대로 두는 오류도 잡도록 날짜를 앞당긴다.
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        int updatedRows = jdbc.update(
                "UPDATE api_key SET expires_at = ? WHERE tenant_id = ? AND id = ?",
                TEST_TODAY.minusDays(1), tenantId, keyId
        );
        assertEquals(1, updatedRows);

        var rotated = keys.rotate(tenantId, "test", keyId);

        LocalDate expected = TEST_TODAY.plusDays(90);
        assertEquals(expected.toString(), rotated.key().expires());
        assertEquals(expected, jdbc.queryForObject(
                "SELECT expires_at FROM api_key WHERE tenant_id = ? AND id = ?",
                LocalDate.class, tenantId, keyId
        ));
    }

    @Test
    @Transactional
    void expiredKeyIsRejected(@Autowired ApiKeyService keys,
                              @Autowired DataSource dataSource) throws Exception {

        //1. A회사에 테스트용 API Key를 발급한다.
        var issuedKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "expired-key-test",
                "test",
                60,
                List.of("secret:scan")
        );

        long keyId = issuedKey.key().id();
        String rawKey = issuedKey.rawKey();

        //2. 발급한 API Key의 만료일을 어제로 변경한다.
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        int updatedRows = jdbcTemplate.update(
                "UPDATE api_key SET expires_at = ? WHERE tenant_id = ? AND id = ?",
                TEST_TODAY.minusDays(1),
                "ten_9f8a2c4e",
                keyId
        );

        assertEquals(1, updatedRows);

        //3. 만료된 API Key로 API를 호출한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("KEY_EXPIRED"));
    }

    @Test
    @Transactional
    void keyExpiringTodayIsStillValid(@Autowired ApiKeyService keys,
                                      @Autowired DataSource dataSource) throws Exception {

        // 1. A회사에 테스트용 API Key를 발급한다.
        var issuedKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "today-expiration-test",
                "test",
                60,
                List.of("secret:scan")
        );

        long keyId = issuedKey.key().id();
        String rawKey = issuedKey.rawKey();

        // 2. 발급한 API Key의 만료일을 오늘로 변경한다.
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        int updatedRows = jdbcTemplate.update(
                "UPDATE api_key SET expires_at = ? WHERE tenant_id = ? AND id = ?",
                TEST_TODAY,
                "ten_9f8a2c4e",
                keyId
        );

        assertEquals(1, updatedRows);

        // 3. 만료일 당일에는 API 호출에 성공해야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));
    }

    @Test
    @Transactional
    void rotatedKeyReplacesOldKey(@Autowired ApiKeyService keys) throws Exception {

        //1. A회사에서 API key를 발급한다.
        var issuedKey = keys.issue(
                "ten_9f8a2c4e",
                "test",
                "rotation-test",
                "test",
                60,
                List.of("secret:scan")
        );

        long keyId = issuedKey.key().id();
        String oldRawKey = issuedKey.rawKey();

        //2. 로테이션 전 기존 키로 API 호출에 성공한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key",oldRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));

        // 3. 기존 API Key를 로테이션한다.
        String body = mvc.perform(post("/portal/api/keys/{id}/rotate", keyId)
                        .with(orgAdmin())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rawKey").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        //4. 신규 키 원본이 기존 키와 다른지 확인한다.
        String newRawKey = JsonPath.read(body, "$.rawKey");

        assertNotEquals(oldRawKey, newRawKey);

        // 5. 로테이션 이후 기존 키는 등록되지 않은 키로 처리되어야 한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", oldRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("INVALID_API_KEY"));

        // 6. 신규 키로 API 호출에 성공한다.
        mvc.perform(post("/v1/secret/scan")
                        .header("X-API-Key", newRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"clean\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leaked").value(false));

        // 7. API Key 목록에 기존 키와 신규 키 원본이 노출되지 않아야 한다.
        String listBody = mvc.perform(get("/portal/api/keys")
                        .with(orgAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + keyId + ")]").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        assertFalse(listBody.contains(oldRawKey));
        assertFalse(listBody.contains(newRawKey));
    }

    @Test
    void portalWritesRequireCsrf() throws Exception {
        mvc.perform(post("/portal/api/keys").with(orgAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"env\":\"live\",\"ratePerMinute\":60,\"scopes\":[\"secret:scan\"]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void sentinelEventCreatesIncidentOnlyWhenRuleMatches() throws Exception {
        // 1. 규칙이 있는 이벤트는 사건이 만들어지고 201이 나온다.
        mvc.perform(post("/v1/sentinel/events")
                    .header("X-API-Key", DEMO_KEY)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.incidentCreated").value(true))
                .andExpect(jsonPath("$.incidentNo").isNotEmpty());

        // 2. 규칙이 없는 이벤트는 오류가 아니라 200이고, 사건은 만드러지지 않는다.
        mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"LOGIN_OK\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incidentCreated").value(false))
                .andExpect(jsonPath("$.incidentNo").isEmpty());
    }

    @Test
    void sentinelEventRejectBadRequestsAndMissingPermission() throws Exception {
        // 키가 없으면 401
        mvc.perform(post("/v1/sentinel/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isUnauthorized());

        // sentinel:write 권한이 없는 키는 403
        mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", CI_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("INSUFFICIENT_SCOPE"));

        // eventType이 비어 있으면 400
        mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test
    @Transactional
    void sentinelIncidentsAreIsolatedByTenant(@Autowired SentinelService sentinelService,
                                              @Autowired ApiKeyService keys) throws Exception {
        // 1. B회사에 sentinel:write 권한이 있는 키를 발급한다.
        String companyBRawKey = keys.issue(
                "ten_00000001", "test", "company-b-sentinel", "test",
                60, List.of("sentinel:write")
        ).rawKey();

        // 2. A회사 키로 사건을 만들고, 번호를 기억한다.
        String bodyA = mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String incidentNoA = JsonPath.read(bodyA, "$.incidentNo");

        // 3. B회사 키로도 사건을 만들고, 번호를 기억한다.
        String bodyB = mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", companyBRawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String incidentNoB = JsonPath.read(bodyB, "$.incidentNo");

        // 4. 각 회사의 사건 목록에는 자기 사건만 있고 상대 사건은 없어야 한다.
        List<String> companyANos = sentinelService.recent("ten_9f8a2c4e", 100).stream()
                .map(incident -> incident.incidentNo()).toList();
        List<String> companyBNos = sentinelService.recent("ten_00000001", 100).stream()
                .map(incident -> incident.incidentNo()).toList();

        assertTrue(companyANos.contains(incidentNoA));
        assertFalse(companyANos.contains(incidentNoB));
        assertTrue(companyBNos.contains(incidentNoB));
        assertFalse(companyBNos.contains(incidentNoA));
    }

    @Test
    @Transactional
    void sentinelIncidentNoHasTwelveHexChars() throws Exception {
        // 사건이 만들어지면 번호는 INC- 뒤에 대문자 16진수 12자리여야 한다.
        String body = mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String incidentNo = JsonPath.read(body, "$.incidentNo");
        assertTrue(incidentNo.matches("INC-[0-9A-F]{12}"), incidentNo);
    }

    @Test
    @Transactional
    void disabledRuleDoesNotCreateIncident(@Autowired DataSource dataSource) throws Exception {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

        // 1. 규칙을 끄기 전, SSRF 규칙으로 만들어진 사건 수를 기억한다.
        Integer before = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM incident WHERE rule_id = ?", Integer.class, "RULE-SSRF-01");

        // 2. SSRF 규칙을 끈다.
        int updatedRows = jdbcTemplate.update("UPDATE detection_rule SET enabled = FALSE WHERE id = ?", "RULE-SSRF-01");
        assertEquals(1, updatedRows);

        // 3. 꺼진 규칙의 이벤트는 오류가 아니라 200이고, 사건은 만들어지지 않는다.
        mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.incidentCreated").value(false));

        // 4. DB에도 사건이 새로 저장되지 않았는지 같은 조건으로 다시 센다
        Integer after = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM incident WHERE rule_id = ?", Integer.class, "RULE-SSRF-01");
        assertEquals(before, after);

        // 5. 다른 규칙은 영향을 받지 않아 여전히 사건이 만들어진다.
        mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"SECRET_LEAK\"}"))
                .andExpect(status().isCreated());

    }

    @Test
    @Transactional
    void incidentCreationIsAudited(@Autowired AuditService auditService) throws Exception {
        // 1. 사건을 하나 만든다.
        String body = mvc.perform(post("/v1/sentinel/events")
                        .header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"" + RULE_EVENT + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String incidentNo = JsonPath.read(body, "$.incidentNo");

        // 2. 감사 기록에 INCIDENT_CREATED가 남고, 대상에 방금 만든 사건 번호가 들어 있어야 한다.
        List<AuditEntry> entries = auditService.recent("ten_9f8a2c4e", 50);
        AuditEntry entry = entries.stream()
                .filter(e -> e.target() != null && e.target().contains(incidentNo))
                .findFirst()
                .orElseThrow(() -> new AssertionError("감사 기록에 사건 번호가 없다: " + incidentNo));

        assertEquals("INCIDENT_CREATED", entry.action());
        assertEquals("SUCCESS", entry.result());
        assertTrue(entry.actor().startsWith("api-key:"), entry.actor());
    }
}
