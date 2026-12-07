package io.verigate.account;

import io.verigate.apikey.ApiKeyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the three demo personas and one known test API key when verigate.demo.enabled=true.
 * SmartInitializingSingleton (not ContextRefreshedEvent): the child servlet context re-publishes refresh
 * events to the root context, so an event listener here would run twice.
 */
@Component
public class DemoDataInitializer implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final AccountMapper accountMapper;
    private final ApiKeyService apiKeyService;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String password;
    private final String demoApiKey;

    public DemoDataInitializer(AccountMapper accountMapper, ApiKeyService apiKeyService, PasswordEncoder passwordEncoder,
                               @Value("${verigate.demo.enabled:false}") boolean enabled,
                               @Value("${verigate.demo.password:}") String password,
                               @Value("${verigate.demo.api-key:}") String demoApiKey) {
        this.accountMapper = accountMapper;
        this.apiKeyService = apiKeyService;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.password = password;
        this.demoApiKey = demoApiKey;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (!enabled || accountMapper.existsTenantByOrgName("acme-fintech-kr")) {
            return;
        }
        String hash = passwordEncoder.encode(password);
        accountMapper.insertTenant("ten_9f8a2c4e", "acme-fintech-kr", "PRO");
        accountMapper.insertTenant("ten_00000001", "verigate-platform", "ENTERPRISE");
        accountMapper.insertAccount("ten_9f8a2c4e", "jihoon.seo@acme-fintech.kr", hash, "서지훈",
                "Lead Security Platform Engineer", "ORG_ADMIN");
        accountMapper.insertAccount("ten_9f8a2c4e", "minsu.kim@acme-fintech.kr", hash, "김민수",
                "Backend API Developer", "DEVELOPER");
        accountMapper.insertAccount("ten_00000001", "ops@verigate.io", hash, "윤재호",
                "Platform SRE & Security Ops", "PLATFORM_OPS");
        apiKeyService.importRaw("ten_9f8a2c4e", "local-demo-key", demoApiKey, 120,
                List.of("domain:inspect", "reliability:probe", "secret:scan", "webhook:verify",
                        "sentinel:write", "security:eval"));
        apiKeyService.importRaw("ten_9f8a2c4e", "staging-ci-scanner", demoApiKey + "_ci", 30,
                List.of("secret:scan", "domain:inspect"));
        log.info("Demo data seeded: 3 accounts, 2 API keys (verigate.demo.enabled=true)");
    }
}
