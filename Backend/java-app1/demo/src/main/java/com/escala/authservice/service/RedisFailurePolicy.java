package com.escala.authservice.service;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public final class RedisFailurePolicy {
    private final boolean localFallback;

    public RedisFailurePolicy(Environment environment) {
        String[] profiles = environment.getActiveProfiles();
        localFallback = profiles.length == 1
                && ("development".equals(profiles[0]) || "test".equals(profiles[0]))
                && "true".equals(environment.getProperty("REDIS_ALLOW_MEMORY_FALLBACK"));
    }

    public void requireLocalFallback() {
        if (!localFallback) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
}
