package com.escala.authservice.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public final class RedisFailurePolicy {
    enum Operation { RATE_LIMIT, LOCK_ACQUIRE, LOCK_RELEASE }

    private final MeterRegistry registry;
    private final boolean localFallback;

    public RedisFailurePolicy(Environment environment, MeterRegistry registry) {
        this.registry = registry;
        String[] profiles = environment.getActiveProfiles();
        localFallback = profiles.length == 1
                && ("development".equals(profiles[0]) || "test".equals(profiles[0]))
                && "true".equals(environment.getProperty("REDIS_ALLOW_MEMORY_FALLBACK"));
    }

    void recordReleaseFailure() {
        record(Operation.LOCK_RELEASE, "cleanup_failed");
    }

    private void record(Operation operation, String outcome) {
        registry.counter("escala.redis.failures",
                "operation", operation.name().toLowerCase(java.util.Locale.ROOT),
                "outcome", outcome).increment();
    }

    void requireLocalFallback(Operation operation) {
        record(operation, localFallback ? "local_fallback" : "blocked");
        if (!localFallback) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
}
