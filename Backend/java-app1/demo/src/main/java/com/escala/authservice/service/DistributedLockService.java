package com.escala.authservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class DistributedLockService {
    private final StringRedisTemplate redisTemplate;
    private final RedisFailurePolicy failurePolicy;
    private final JdbcTemplate jdbcTemplate;

    private static final String CONCURRENT_OPERATION = "Ja existe uma operacao concorrente em andamento para este recurso";
    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>("""
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            end
            return 0
            """, Long.class);

    private record LocalLease(String owner, long expiresAt) {}

    private final Map<String, LocalLease> localLocks = new ConcurrentHashMap<>();

    @Value("${application.locks.schedule-generate-ttl:PT2M}")
    private Duration scheduleGenerateTtl;

    @Value("${application.locks.schedule-cycle-ttl:PT1M}")
    private Duration scheduleCycleTtl;

    public LockHandle acquireScheduleGenerationLock(UUID companyId, int year, int month) {
        return acquire(lockKey("schedule-generate", companyId + ":" + year + ":" + month), scheduleGenerateTtl);
    }

    public LockHandle acquireScheduleCycleLock(UUID companyId, UUID cyclePublicId) {
        return acquire(lockKey("schedule-cycle", companyId + ":" + cyclePublicId), scheduleCycleTtl);
    }

    private LockHandle acquire(String key, Duration ttl) {
        // The transaction guard survives loss of the Redis key and ends at commit/rollback.
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            Boolean reserved = jdbcTemplate.queryForObject(
                    "select pg_try_advisory_xact_lock(hashtextextended(?, 0))", Boolean.class, key);
            if (!Boolean.TRUE.equals(reserved)) {
                throw new IllegalStateException(CONCURRENT_OPERATION);
            }
        }
        String value = UUID.randomUUID().toString();

        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, value, ttl);
            if (Boolean.TRUE.equals(acquired)) {
                return new LockHandle(key, value, false);
            }
            if (Boolean.FALSE.equals(acquired)) {
                throw new IllegalStateException(CONCURRENT_OPERATION);
            }
        } catch (DataAccessException ignored) {
            // Only the explicit local policy below may authorize an in-process decision.
        }

        failurePolicy.requireLocalFallback(RedisFailurePolicy.Operation.LOCK_ACQUIRE);
        long now = System.currentTimeMillis();
        LocalLease candidate = new LocalLease(value, now + ttl.toMillis());
        LocalLease lease = localLocks.compute(key, (ignored, existing) ->
                existing == null || existing.expiresAt() <= now ? candidate : existing);
        if (lease == candidate) {
            return new LockHandle(key, value, true);
        }
        throw new IllegalStateException(CONCURRENT_OPERATION);
    }

    public void release(LockHandle handle) {
        if (handle == null) {
            return;
        }
        // JPA can flush after the service method returns. Keep the lease until that outcome.
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    releaseOwned(handle);
                }
            });
            return;
        }
        releaseOwned(handle);
    }

    private void releaseOwned(LockHandle handle) {
        if (handle.localFallback()) {
            localLocks.computeIfPresent(handle.key(), (key, lease) ->
                    lease.owner().equals(handle.value()) ? null : lease);
            return;
        }
        try {
            redisTemplate.execute(RELEASE, List.of(handle.key()), handle.value());
        } catch (DataAccessException ignored) {
            failurePolicy.recordReleaseFailure();
            // A falha de limpeza não autoriza excluir o lock de outro titular. O TTL limita a espera.
        }
    }

    private String lockKey(String namespace, String id) {
        return "escala:" + namespace + ":" + id;
    }

    public record LockHandle(String key, String value, boolean localFallback) {
    }
}
