package io.verigate.apikey;

import io.verigate.common.audit.AuditAction;
import io.verigate.common.audit.AuditService;
import io.verigate.common.web.ApiException;
import io.verigate.common.web.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;

/**
 * API key lifecycle. Raw key format: {@code vg_<env>_<32 hex>}; only SHA-256(raw) and a short display prefix
 * are stored. SHA-256 (not bcrypt) is fine here because keys are 128-bit random — not guessable passwords —
 * and the lookup must be an indexed equality match on every request.
 */
@Service
public class ApiKeyService {

    public static final String SCOPE_REGEX =
            "domain:inspect|reliability:probe|secret:scan|webhook:verify|sentinel:write|security:eval";
    private static final int VALID_DAYS = 90;

    private final ApiKeyMapper mapper;
    private final AuditService auditService;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public ApiKeyService(ApiKeyMapper mapper, AuditService auditService, Clock clock) {
        this.mapper = mapper;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ApiKeyView> list(String tenantId) {
        return mapper.findAllByTenant(tenantId).stream().map(ApiKeyView::from).toList();
    }

    @Transactional
    public IssuedKey issue(String tenantId, String actor, String name, String env, int ratePerMinute, List<String> scopes) {
        String raw = generate(env);
        ApiKeyMapper.NewApiKey row = new ApiKeyMapper.NewApiKey();
        row.tenantId = tenantId;
        row.name = (name == null || name.isBlank()) ? "custom-service" : name.trim();
        row.keyPrefix = prefixOf(raw);
        row.keyHash = sha256(raw);
        row.scopes = String.join(",", scopes);
        row.ratePerMinute = ratePerMinute;
        row.expiresAt = LocalDate.now(clock).plusDays(VALID_DAYS);
        mapper.insert(row);
        auditService.record(tenantId, actor, AuditAction.ISSUE_API_KEY, row.keyPrefix + " (" + row.name + ")");
        return new IssuedKey(ApiKeyView.from(mapper.findByTenantAndId(tenantId, row.id)), raw);
    }

    /** Seeds a key with a KNOWN raw value — used only by the demo data initializer. */
    @Transactional
    public void importRaw(String tenantId, String name, String raw, int ratePerMinute, List<String> scopes) {
        ApiKeyMapper.NewApiKey row = new ApiKeyMapper.NewApiKey();
        row.tenantId = tenantId;
        row.name = name;
        row.keyPrefix = prefixOf(raw);
        row.keyHash = sha256(raw);
        row.scopes = String.join(",", scopes);
        row.ratePerMinute = ratePerMinute;
        row.expiresAt = LocalDate.now(clock).plusDays(VALID_DAYS);
        mapper.insert(row);
    }

    @Transactional
    public ApiKeyView revoke(String tenantId, String actor, long id) {
        ApiKey key = require(tenantId, id);
        mapper.revoke(tenantId, id);
        auditService.record(tenantId, actor, AuditAction.REVOKE_API_KEY, key.getKeyPrefix() + " (" + key.getName() + ")");
        return ApiKeyView.from(mapper.findByTenantAndId(tenantId, id));
    }

    @Transactional
    public IssuedKey rotate(String tenantId, String actor, long id) {
        ApiKey key = require(tenantId, id);
        if (!"ACTIVE".equals(key.getStatus())) {
            throw new ApiException(ErrorCode.KEY_REVOKED, HttpStatus.CONFLICT, "폐기된 키는 로테이션할 수 없습니다.");
        }
        String env = key.getKeyPrefix().startsWith("vg_test_") ? "test" : "live";
        String raw = generate(env);
        mapper.rotate(tenantId, id, prefixOf(raw), sha256(raw), LocalDate.now(clock).plusDays(VALID_DAYS));
        auditService.record(tenantId, actor, AuditAction.ROTATE_API_KEY, key.getName() + " -> " + prefixOf(raw));
        return new IssuedKey(ApiKeyView.from(mapper.findByTenantAndId(tenantId, id)), raw);
    }

    /** Auth-filter lookup. Returns null when unknown. */
    public ApiKey findByRawKey(String raw) {
        if (!raw.startsWith("vg_") || raw.length() > 100) {
            return null;
        }
        return mapper.findByHash(sha256(raw));
    }

    public void touch(long id) {
        mapper.touch(id);
    }

    public boolean isEmpty() {
        return mapper.countAll() == 0;
    }

    private ApiKey require(String tenantId, long id) {
        ApiKey key = mapper.findByTenantAndId(tenantId, id);
        if (key == null) { // other tenant's key looks exactly like a missing key
            throw new ApiException(ErrorCode.KEY_NOT_FOUND, "API Key를 찾을 수 없습니다.");
        }
        return key;
    }

    private String generate(String env) {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return "vg_" + ("test".equals(env) ? "test" : "live") + "_" + HexFormat.of().formatHex(bytes);
    }

    static String prefixOf(String raw) {
        return raw.substring(0, Math.min(12, raw.length())) + "...";
    }

    static String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
