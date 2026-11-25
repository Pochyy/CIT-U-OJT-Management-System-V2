package com.citu.ojt.auth.service;

import com.citu.ojt.common.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class AuthRateLimiter {

    private final ConcurrentMap<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public AuthRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void check(String key, int limit, Duration window) {
        attempts.compute(key, (ignored, queue) -> {
            Deque<Instant> pruned = prune(queue, window);
            if (pruned.size() >= limit) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "TOO_MANY_ATTEMPTS",
                        "Too many attempts. Please try again later."
                );
            }
            return pruned;
        });
    }

    public void record(String key, Duration window) {
        attempts.compute(key, (ignored, queue) -> {
            Deque<Instant> pruned = prune(queue, window);
            pruned.addLast(Instant.now(clock));
            return pruned;
        });
    }

    public void clear(String key) {
        attempts.remove(key);
    }

    private Deque<Instant> prune(Deque<Instant> queue, Duration window) {
        Deque<Instant> pruned = queue == null ? new ArrayDeque<>() : queue;
        Instant cutoff = Instant.now(clock).minus(window);
        while (!pruned.isEmpty() && pruned.peekFirst().isBefore(cutoff)) {
            pruned.removeFirst();
        }
        return pruned;
    }
}
