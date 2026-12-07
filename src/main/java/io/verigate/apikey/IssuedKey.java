package io.verigate.apikey;

/** Returned exactly once, right after issue/rotate. {@code rawKey} is never persisted. */
public record IssuedKey(ApiKeyView key, String rawKey) {
}
