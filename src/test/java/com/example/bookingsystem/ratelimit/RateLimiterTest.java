package com.example.bookingsystem.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private final long[] now = {0};
    private final RateLimiter limiter = new RateLimiter(() -> now[0]);

    @Test
    void blocksAfterTheLimitAndAllowsAgainWhenTheWindowEnds() {
        Duration minute = Duration.ofMinutes(1);

        for (int i = 0; i < 3; i++) {
            assertThat(limiter.check("login:1.1.1.1", 3, minute).allowed()).isTrue();
        }
        RateLimiter.Decision blocked = limiter.check("login:1.1.1.1", 3, minute);
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfterSeconds()).isEqualTo(60);

        now[0] = 30_000;
        RateLimiter.Decision stillBlocked = limiter.check("login:1.1.1.1", 3, minute);
        assertThat(stillBlocked.allowed()).isFalse();
        assertThat(stillBlocked.retryAfterSeconds()).isEqualTo(30);

        now[0] = 60_000;
        assertThat(limiter.check("login:1.1.1.1", 3, minute).allowed()).isTrue();
    }

    @Test
    void differentKeysHaveSeparateCounters() {
        Duration minute = Duration.ofMinutes(1);

        limiter.check("login:1.1.1.1", 1, minute);
        assertThat(limiter.check("login:1.1.1.1", 1, minute).allowed()).isFalse();
        assertThat(limiter.check("login:2.2.2.2", 1, minute).allowed()).isTrue();
        assertThat(limiter.check("register:1.1.1.1", 1, minute).allowed()).isTrue();
    }

    @Test
    void purgeRemovesFinishedWindows() {
        Duration minute = Duration.ofMinutes(1);

        limiter.check("login:1.1.1.1", 1, minute);
        limiter.check("login:1.1.1.1", 1, minute);       // over the limit now
        now[0] = 120_000;
        limiter.purgeExpired();

        assertThat(limiter.check("login:1.1.1.1", 1, minute).allowed()).isTrue();
    }
}