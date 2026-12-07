package io.verigate.common.tenant;

/**
 * Current tenant for the executing request thread.
 *
 * <p>Stage 1 uses a plain {@link ThreadLocal} that MUST be cleared in a finally block
 * ({@link TenantContextFilter}); with pooled threads a forgotten clear() leaks one tenant's id into
 * another tenant's request. Stage 2 (Spring Boot 4 / Java 25) replaces this with {@code ScopedValue}.
 */
public final class TenantContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(String tenantId) {
        CURRENT.set(tenantId);
    }

    /** @throws IllegalStateException when no tenant is bound — never fall back to "all tenants". */
    public static String require() {
        String tenantId = CURRENT.get();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant bound to the current request");
        }
        return tenantId;
    }

    public static String getOrNull() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
