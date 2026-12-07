package io.verigate.common.security;

import java.util.Set;

/** Principal of a request authenticated with X-API-Key. */
public record ApiKeyPrincipal(long keyId, String keyName, String tenantId, Set<String> scopes) implements TenantAware {

    @Override
    public String getTenantId() {
        return tenantId;
    }
}
