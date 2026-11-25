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
public class LoginRateLimiter {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final ConcurrentMap<String, Deque<Instant>> failures = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void checkAllowed(String key) {
        failures.compute(key, (ignored, queue) -> {
            Deque<Instant> pruned = prune(queue);
            if (pruned.size() >= MAX_FAILURES) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "TOO_MANY_ATTEMPTS",
                        "Too many failed login attempts. Try again later."
                );
            }
            return pruned;
        });
    }

    public void recordFailure(String key) {
        failures.compute(key, (ignored, queue) -> {
            Deque<Instant> pruned = prune(queue);
            pruned.addLast(Instant.now(clock));
            return pruned;
        });
    }

    public void clear(String key) {
        failures.remove(key);
    }

    private Deque<Instant> prune(Deque<Instant> queue) {
        Deque<Instant> pruned = queue == null ? new ArrayDeque<>() : queue;
        Instant cutoff = Instant.now(clock).minus(WINDOW);
        while (!pruned.isEmpty() && pruned.peekFirst().isBefore(cutoff)) {
            pruned.removeFirst();
        }
        return pruned;
    }
}
