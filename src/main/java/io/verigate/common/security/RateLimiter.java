package io.verigate.common.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window (1 minute) in-memory rate limiter per API key.
 * Good enough for a single node; replace with Redis (INCR + EXPIRE) when running more than one instance.
 * <p>
 * 시간은 {@link Clock}으로 읽는다. 테스트에서 시계를 고정·이동시켜 "1분이 지나면 초기화되는지"를 확인하기 위해서다.
 */
@Component
public class RateLimiter {

    private static final long WINDOW_MILLIS = 60_000;

    /**
     * 한 번의 호출에 대한 판정 결과. 필터가 응답 헤더(X-RateLimit-*, Retry-After)를 쓸 때 그대로 사용한다.
     *
     * @param allowed      이번 호출을 통과시켜도 되는지
     * @param limit        분당 한도
     * @param remaining    이번 호출 이후 현재 창(분)에서 더 보낼 수 있는 횟수 (0 미만으로 내려가지 않음)
     * @param resetSeconds 현재 창이 끝날 때까지 남은 초 (1~60)
     */
    public record Decision(boolean allowed, int limit, int remaining, long resetSeconds) {
    }

    private record Window(long minute, AtomicInteger count) {
    }

    private final ConcurrentHashMap<Long, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    /** 운영용: 시스템 시계. (생성자가 여러 개면 Spring은 인자 없는 생성자를 쓴다) */
    public RateLimiter() {
        this(Clock.systemUTC());
    }

    /** 테스트용: 시계를 바꿔 끼울 수 있다. */
    RateLimiter(Clock clock) {
        this.clock = clock;
    }

    public Decision tryAcquire(long keyId, int limitPerMinute) {
        long nowMillis = clock.millis();
        long minute = nowMillis / WINDOW_MILLIS;
        Window window = windows.compute(keyId, (id, w) ->
                (w == null || w.minute() != minute) ? new Window(minute, new AtomicInteger()) : w);
        int used = window.count().incrementAndGet();
        long resetSeconds = (WINDOW_MILLIS - nowMillis % WINDOW_MILLIS + 999) / 1000; // 남은 ms를 초로 올림
        return new Decision(used <= limitPerMinute, limitPerMinute,
                Math.max(0, limitPerMinute - used), resetSeconds);
    }
}
