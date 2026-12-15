package io.verigate.common.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimiterTest {

    /** 테스트마다 시간을 직접 움직일 수 있는 시계. */
    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }

    // 12:00:00.000 정각 — 분 경계에서 시작해야 남은 시간 계산을 예측할 수 있다
    private static final Instant MINUTE_START = Instant.parse("2026-12-15T12:00:00Z");

    @Test
    @DisplayName("한도 안의 호출은 통과하고 남은 횟수가 하나씩 줄어든다")
    void allowsCallsWithinLimit() {
        // given: 분당 3회 한도
        RateLimiter limiter = new RateLimiter(new MutableClock(MINUTE_START));

        // when
        RateLimiter.Decision first = limiter.tryAcquire(1L, 3);
        RateLimiter.Decision second = limiter.tryAcquire(1L, 3);
        RateLimiter.Decision third = limiter.tryAcquire(1L, 3);

        // then
        assertTrue(first.allowed());
        assertEquals(3, first.limit());
        assertEquals(2, first.remaining());
        assertEquals(1, second.remaining());
        assertTrue(third.allowed());
        assertEquals(0, third.remaining());
    }

    @Test
    @DisplayName("한도를 넘으면 거절되고 남은 횟수는 0에서 멈춘다")
    void rejectsCallOverLimit() {
        // given: 분당 2회 한도를 이미 다 쓴 키
        RateLimiter limiter = new RateLimiter(new MutableClock(MINUTE_START));
        limiter.tryAcquire(1L, 2);
        limiter.tryAcquire(1L, 2);

        // when
        RateLimiter.Decision over = limiter.tryAcquire(1L, 2);
        RateLimiter.Decision overAgain = limiter.tryAcquire(1L, 2);

        // then
        assertFalse(over.allowed());
        assertEquals(0, over.remaining());
        assertFalse(overAgain.allowed());
        assertEquals(0, overAgain.remaining());
    }

    @Test
    @DisplayName("다음 분이 되면 창이 초기화되어 다시 호출할 수 있다")
    void resetsAtNextMinute() {
        // given: 한도를 다 쓴 상태
        MutableClock clock = new MutableClock(MINUTE_START.plusSeconds(50));
        RateLimiter limiter = new RateLimiter(clock);
        limiter.tryAcquire(1L, 1);
        assertFalse(limiter.tryAcquire(1L, 1).allowed());

        // when: 10초 지나 다음 분(12:01:00)이 된다
        clock.advance(Duration.ofSeconds(10));
        RateLimiter.Decision next = limiter.tryAcquire(1L, 1);

        // then
        assertTrue(next.allowed());
        assertEquals(0, next.remaining());
    }

    @Test
    @DisplayName("한도는 키마다 따로 센다")
    void countsEachKeySeparately() {
        // given: 1번 키가 한도를 다 썼다
        RateLimiter limiter = new RateLimiter(new MutableClock(MINUTE_START));
        limiter.tryAcquire(1L, 1);

        // when: 2번 키가 호출한다
        RateLimiter.Decision otherKey = limiter.tryAcquire(2L, 1);

        // then: 1번 키의 사용량과 상관없이 통과한다
        assertTrue(otherKey.allowed());
    }

    @Test
    @DisplayName("resetSeconds는 현재 분이 끝날 때까지 남은 초를 올림한 값이다")
    void resetSecondsIsTimeLeftInWindow() {
        // given: 정각, 45초, 59.5초 시점의 시계
        RateLimiter atStart = new RateLimiter(new MutableClock(MINUTE_START));
        RateLimiter at45s = new RateLimiter(new MutableClock(MINUTE_START.plusSeconds(45)));
        RateLimiter at59_5s = new RateLimiter(new MutableClock(MINUTE_START.plusMillis(59_500)));

        // when / then
        assertEquals(60, atStart.tryAcquire(1L, 5).resetSeconds());
        assertEquals(15, at45s.tryAcquire(1L, 5).resetSeconds());
        // 남은 0.5초는 1초로 올림 (0이면 "지금 바로 다시 해도 된다"로 오해할 수 있음)
        assertEquals(1, at59_5s.tryAcquire(1L, 5).resetSeconds());
    }
}
