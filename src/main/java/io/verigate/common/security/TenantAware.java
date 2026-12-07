package io.verigate.common.security;

/** A principal that belongs to exactly one tenant (portal user or API key). */
public interface TenantAware {
    String getTenantId();
}
