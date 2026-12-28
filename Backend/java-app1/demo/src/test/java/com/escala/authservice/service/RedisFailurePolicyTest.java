package com.escala.authservice.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RedisFailurePolicyTest {
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    @Test
    void distinguishesBlockedOperationsAndCleanupWithoutResourceLabels() {
        var policy = new RedisFailurePolicy(new MockEnvironment(), registry);
        assertThrows(ResponseStatusException.class,
                () -> policy.requireLocalFallback(RedisFailurePolicy.Operation.LOCK_ACQUIRE));
        policy.recordReleaseFailure();
        assertEquals(1, registry.get("escala.redis.failures")
                .tags("operation", "lock_acquire", "outcome", "blocked").counter().count());
        assertEquals(1, registry.get("escala.redis.failures")
                .tags("operation", "lock_release", "outcome", "cleanup_failed").counter().count());
        registry.getMeters().forEach(meter -> assertEquals(2, meter.getId().getTags().size()));
    }

    private DistributedLockService locks(boolean optIn, String... profiles) {
        var env = new MockEnvironment();
        env.setActiveProfiles(profiles);
        if (optIn) env.setProperty("REDIS_ALLOW_MEMORY_FALLBACK", "true");
        var redis = mock(StringRedisTemplate.class);
        when(redis.opsForValue()).thenThrow(new QueryTimeoutException("synthetic"));
        var service = new DistributedLockService(redis, new RedisFailurePolicy(env, registry), mock(org.springframework.jdbc.core.JdbcTemplate.class));
        ReflectionTestUtils.setField(service, "scheduleCycleTtl", Duration.ofMinutes(1));
        return service;
    }

    @ParameterizedTest
    @ValueSource(strings = {"development", "test"})
    void localModeRequiresOptIn(String profile) {
        UUID id = UUID.randomUUID();
        var error = assertThrows(ResponseStatusException.class,
                () -> locks(false, profile).acquireScheduleCycleLock(id, id));
        assertEquals(503, error.getStatusCode().value());
        var service = locks(true, profile);
        var lock = service.acquireScheduleCycleLock(id, id);
        assertTrue(lock.localFallback());
        assertEquals(1, registry.get("escala.redis.failures")
                .tags("operation", "lock_acquire", "outcome", "local_fallback").counter().count());
        assertThrows(IllegalStateException.class, () -> service.acquireScheduleCycleLock(id, id));
        service.release(lock);
    }

    @Test
    void refusesUnknownMissingMixedOrProtectedProfilesEvenWithOptIn() {
        for (String[] profiles : new String[][]{{}, {"unknown"}, {"homolog"}, {"production"},
                {"development", "production"}, {"test", "development"}}) {
            var error = assertThrows(ResponseStatusException.class,
                    () -> locks(true, profiles).acquireScheduleGenerationLock(UUID.randomUUID(), 2026, 12));
            assertEquals(503, error.getStatusCode().value());
        }
    }
}
