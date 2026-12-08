package com.example.bookingsystem.ratelimit;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RateLimiter {

    public record Decision(boolean allowed, long retryAfterSeconds) {
    }

    private record Window(long startMillis, long windowMillis, int count) {
    }

    private final LongSupplier clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public RateLimiter() {
        this(System::currentTimeMillis);
    }

    // used by tests, which control the clock
    RateLimiter(LongSupplier clock) {
        this.clock = clock;
    }

    public Decision check(String key, int limit, Duration window) {
        long now = clock.getAsLong();
        long windowMillis = window.toMillis();

        Window updated = windows.compute(key, (name, current) -> {
            if (current == null || now - current.startMillis() >= current.windowMillis()) {
                return new Window(now, windowMillis, 1);
            }
            return new Window(current.startMillis(), current.windowMillis(), current.count() + 1);
        });

        long retryAfterMillis = updated.startMillis() + updated.windowMillis() - now;
        long retryAfterSeconds = Math.max(1, (retryAfterMillis + 999) / 1000);
        return new Decision(updated.count() <= limit, retryAfterSeconds);
    }

    /** Removes finished windows, so the map does not grow forever. */
    @Scheduled(fixedDelay = 300_000)
    public void purgeExpired() {
        long now = clock.getAsLong();
        windows.entrySet().removeIf(entry -> now - entry.getValue().startMillis() >= entry.getValue().windowMillis());
    }
}