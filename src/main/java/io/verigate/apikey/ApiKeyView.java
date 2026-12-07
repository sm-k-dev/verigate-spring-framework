package io.verigate.apikey;

import java.util.List;

/** What the portal JS renders (shape matches the prototype's apiKeys array). */
public record ApiKeyView(long id, String name, String prefix, List<String> scopes, String rate,
                         String status, String expires, String lastUsedAt) {

    static ApiKeyView from(ApiKey k) {
        return new ApiKeyView(k.getId(), k.getName(), k.getKeyPrefix(), List.copyOf(k.scopeSet()),
                k.getRatePerMinute() + " req/m", k.getStatus(),
                k.getExpiresAt() == null ? null : k.getExpiresAt().toString(),
                k.getLastUsedAt() == null ? null : k.getLastUsedAt().withNano(0).toString());
    }
}
