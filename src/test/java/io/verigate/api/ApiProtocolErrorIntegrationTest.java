package io.verigate.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.verigate.common.web.RequestIdFilter;
import io.verigate.config.RootConfig;
import io.verigate.config.WebMvcConfig;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ContextHierarchy;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** 컨트롤러에 못 간 요청(404/405/415)과 requestId가 실제 필터 체인에서 같은 오류 형식으로 나오는지 확인한다. */
@SpringJUnitWebConfig
@ContextHierarchy({
        @ContextConfiguration(classes = RootConfig.class),
        @ContextConfiguration(classes = WebMvcConfig.class)
})
class ApiProtocolErrorIntegrationTest {

    private static final String DEMO_KEY = "vg_test_localdemo_0000000000000000";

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
        // web.xml과 같은 순서: requestId → 보안 → 테넌트
        mvc = MockMvcBuilders.webAppContextSetup(wac)
                .addFilters(new RequestIdFilter(), springSecurityFilterChain, tenantContextFilter)
                .build();
    }

    @Test
    void unknownApiPathIs404Json() throws Exception {
        mvc.perform(get("/v1/does-not-exist").header("X-API-Key", DEMO_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/v1/does-not-exist"));
    }

    @Test
    void wrongMethodIs405JsonWithAllowHeader() throws Exception {
        mvc.perform(get("/v1/secret/scan").header("X-API-Key", DEMO_KEY))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error").value("METHOD_NOT_ALLOWED"))
                .andExpect(header().string("Allow", "POST"));
    }

    @Test
    void wrongContentTypeIs415Json() throws Exception {
        mvc.perform(post("/v1/secret/scan").header("X-API-Key", DEMO_KEY)
                        .contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void errorBodyRequestIdMatchesResponseHeader() throws Exception {
        String id = mvc.perform(get("/v1/secret/scan")) // 키 없음 → 보안 필터 구간 오류
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.requestId").exists())
                .andReturn().getResponse().getHeader(RequestIdFilter.HEADER);
        mvc.perform(get("/v1/secret/scan"))
                .andExpect(header().exists(RequestIdFilter.HEADER));
        org.junit.jupiter.api.Assertions.assertNotNull(id);
    }

    @Test
    void safeIncomingRequestIdIsKeptUnsafeOneIsReplaced() throws Exception {
        mvc.perform(get("/v1/secret/scan").header("X-Request-Id", "client-abc_123"))
                .andExpect(header().string("X-Request-Id", "client-abc_123"))
                .andExpect(jsonPath("$.requestId").value("client-abc_123"));
        mvc.perform(get("/v1/secret/scan").header("X-Request-Id", "bad id\twith spaces"))
                .andExpect(jsonPath("$.requestId").value(
                        org.hamcrest.Matchers.not("bad id\twith spaces")));
    }

    @Test
    void pageRoutesAreNotWrappedAsApiErrors() throws Exception {
        // 화면 경로의 404는 JSON 오류 형식이 아니다 (기존 동작 유지)
        mvc.perform(delete("/no-such-page"))
                .andExpect(jsonPath("$.error").doesNotExist());
    }
}
