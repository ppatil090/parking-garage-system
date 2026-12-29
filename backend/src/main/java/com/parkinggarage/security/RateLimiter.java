package com.parkinggarage.security;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Counts requests per caller in whole minutes. The counts start again each minute, so memory stays
 * small. They live in this server only: several copies would need a shared store.
 */
@Component
public class RateLimiter {

    private record Minute(long number, ConcurrentHashMap<String, AtomicInteger> counts) {}

    private final Clock clock;
    private final int requestsPerMinute;
    private final int signInsPerMinute;
    private volatile Minute current = new Minute(-1, new ConcurrentHashMap<>());

    RateLimiter(Clock clock, @Value("${app.rate-limit.requests-per-minute}") int requestsPerMinute,
            @Value("${app.rate-limit.sign-ins-per-minute}") int signInsPerMinute) {
        this.clock = clock;
        this.requestsPerMinute = requestsPerMinute;
        this.signInsPerMinute = signInsPerMinute;
    }

    void countRequest(String caller) {
        count("request " + caller, requestsPerMinute, "Too many requests. Wait a moment, then try again.");
    }

    /** Slows down password guessing against one account, wherever it comes from. */
    void countSignIn(String username) {
        count("sign-in " + username, signInsPerMinute, "Too many sign-in attempts. Wait a minute, then try again.");
    }

    private void count(String key, int limit, String message) {
        long second = clock.instant().getEpochSecond();
        if (counts(second / 60).computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet() > limit) {
            throw new TooManyRequestsException(message, 60 - second % 60);
        }
    }

    private ConcurrentHashMap<String, AtomicInteger> counts(long minute) {
        if (current.number() != minute) {
            synchronized (this) {
                if (current.number() != minute) {
                    current = new Minute(minute, new ConcurrentHashMap<>());
                }
            }
        }
        return current.counts();
    }
}
