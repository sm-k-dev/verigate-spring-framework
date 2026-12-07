package io.verigate.common.security;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window (1 minute) in-memory rate limiter per API key.
 * Good enough for a single node; replace with Redis (INCR + EXPIRE) when running more than one instance.
 */
@Component
public class RateLimiter {

    private record Window(long minute, AtomicInteger count) {
    }

    private final ConcurrentHashMap<Long, Window> windows = new ConcurrentHashMap<>();

    /** @return seconds until the window resets when the limit is exceeded, or 0 when the call is allowed */
    public long tryAcquire(long keyId, int limitPerMinute) {
        long nowMillis = System.currentTimeMillis();
        long minute = nowMillis / 60_000;
        Window window = windows.compute(keyId, (id, w) ->
                (w == null || w.minute() != minute) ? new Window(minute, new AtomicInteger()) : w);
        if (window.count().incrementAndGet() > limitPerMinute) {
            return 60 - (nowMillis / 1000) % 60;
        }
        return 0;
    }
}
