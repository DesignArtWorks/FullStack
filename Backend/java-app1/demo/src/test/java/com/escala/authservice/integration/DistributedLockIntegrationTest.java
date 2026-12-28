package com.escala.authservice.integration;

import com.escala.authservice.service.DistributedLockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DistributedLockIntegrationTest extends AbstractIntegrationTest {
    private final UUID companyId = UUID.randomUUID();

    @Autowired
    private DistributedLockService distributedLockService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void generationRemainsExclusiveAfterRedisKeyLossUntilRollback() {
        var transaction = new TransactionTemplate(transactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.executeWithoutResult(first -> {
            var lock = distributedLockService.acquireScheduleGenerationLock(companyId, 2026, 7);
            distributedLockService.release(lock);
            assertThat(stringRedisTemplate.hasKey(lock.key())).isTrue();
            assertThat(stringRedisTemplate.delete(lock.key())).isTrue();

            transaction.executeWithoutResult(second -> {
                assertThatThrownBy(() -> distributedLockService.acquireScheduleGenerationLock(companyId, 2026, 7))
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("operacao concorrente");
                var otherMonth = distributedLockService.acquireScheduleGenerationLock(companyId, 2026, 8);
                distributedLockService.release(otherMonth);
            });
            first.setRollbackOnly();
        });

        var resumed = transaction.execute(status -> {
            var lock = distributedLockService.acquireScheduleGenerationLock(companyId, 2026, 7);
            distributedLockService.release(lock);
            return lock;
        });
        assertThat(resumed).isNotNull();
        assertThat(stringRedisTemplate.hasKey(resumed.key())).isFalse();
    }

    @Test
    void acquiresAndReleasesScheduleCycleLockUsingRedis() {
        UUID cyclePublicId = UUID.randomUUID();

        DistributedLockService.LockHandle first = distributedLockService.acquireScheduleCycleLock(companyId, cyclePublicId);

        assertThat(first.localFallback()).isFalse();
        assertThatThrownBy(() -> distributedLockService.acquireScheduleCycleLock(companyId, cyclePublicId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("operacao concorrente");

        distributedLockService.release(first);

        DistributedLockService.LockHandle second = distributedLockService.acquireScheduleCycleLock(companyId, cyclePublicId);
        assertThat(second.localFallback()).isFalse();
        distributedLockService.release(second);
    }

    @Test
    void lateReleaseCannotDeleteSuccessorOrOtherTenantLock() {
        UUID cycle = UUID.randomUUID();
        var first = distributedLockService.acquireScheduleCycleLock(companyId, cycle);
        assertThat(stringRedisTemplate.delete(first.key())).isTrue();
        var successor = distributedLockService.acquireScheduleCycleLock(companyId, cycle);
        var other = distributedLockService.acquireScheduleCycleLock(UUID.randomUUID(), cycle);
        try {
            distributedLockService.release(first);
            assertThat(stringRedisTemplate.opsForValue().get(successor.key())).isEqualTo(successor.value());
            assertThat(stringRedisTemplate.opsForValue().get(other.key())).isEqualTo(other.value());
        } finally {
            distributedLockService.release(successor);
            distributedLockService.release(other);
        }
    }
}
