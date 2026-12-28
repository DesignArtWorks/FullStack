package com.escala.authservice.service;

import com.escala.authservice.dto.scheduling.CyclePublicationPreviewResponse;
import com.escala.authservice.dto.scheduling.CycleValidationAlertResponse;
import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCycleStatus;
import com.escala.authservice.entity.User;
import com.escala.authservice.repository.ScheduleCycleRepository;
import com.escala.authservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ScheduleCyclePublicationService {
    private static final Set<ScheduleCycleStatus> PUBLISHABLE = EnumSet.of(
            ScheduleCycleStatus.RASCUNHO, ScheduleCycleStatus.EM_VALIDACAO, ScheduleCycleStatus.RETIFICADO);

    private final ScheduleCycleService scheduleCycleService;
    private final ScheduleCycleValidationService validationService;
    private final ScheduleCycleRepository scheduleCycleRepository;
    private final CurrentUserService currentUserService;
    private final DistributedLockService distributedLockService;
    private final CycleShiftPublicationService cycleShiftPublicationService;
    private final CyclePublicationUndoService cyclePublicationUndoService;

    @Transactional
    public ScheduleCycle publish(String email, UUID cyclePublicId, String previewReference) {
        UUID companyId = scheduleCycleService.requireCanManage(email);
        DistributedLockService.LockHandle lockHandle = distributedLockService.acquireScheduleCycleLock(companyId, cyclePublicId);
        try {
            ScheduleCycle cycle = scheduleCycleService.getCycle(email, cyclePublicId);
            if (cycle.getStatus() == ScheduleCycleStatus.PUBLICADO) {
                return cycle;
            }
            requirePublishable(email, cycle);

            User requester = currentUserService.requireCurrentUser(email);
            if (!cycleShiftPublicationService.isEnabled()) {
                return markPublished(cycle, requester);
            }
            // Compartilha o bloqueio da geracao automatica: as duas gravam a escala do mesmo mes (FR-011).
            DistributedLockService.LockHandle monthLock = distributedLockService.acquireScheduleGenerationLock(
                    companyId, cycle.getYear(), cycle.getMonth());
            try {
                cycleShiftPublicationService.publishShifts(cycle, requester, previewReference);
                return markPublished(cycle, requester);
            } finally {
                distributedLockService.release(monthLock);
            }
        } finally {
            distributedLockService.release(lockHandle);
        }
    }

    @Transactional(readOnly = true)
    public CyclePublicationPreviewResponse preview(String email, UUID cyclePublicId) {
        scheduleCycleService.requireCanManage(email);
        ScheduleCycle cycle = scheduleCycleService.getCycle(email, cyclePublicId);
        requirePublishable(email, cycle);
        return cycleShiftPublicationService.preview(cycle, currentUserService.requireCurrentUser(email));
    }

    private void requirePublishable(String email, ScheduleCycle cycle) {
        if (!PUBLISHABLE.contains(cycle.getStatus())) {
            throw new IllegalStateException("Somente ciclos em rascunho, validacao ou retificacao podem ser publicados");
        }
        List<CycleValidationAlertResponse> alerts = validationService.validateCycle(email, cycle.getPublicId());
        boolean hasUnacknowledgedCriticalAlert = alerts.stream()
                .anyMatch(alert -> "CRITICAL".equals(alert.severity()) && !alert.acknowledged());
        if (hasUnacknowledgedCriticalAlert) {
            throw new IllegalStateException("Existem alertas criticos sem ciencia antes da publicacao");
        }
    }

    /** Desfaz a versao vigente. Funciona tambem com a gravacao desligada, que e quando a recuperacao pode ser necessaria. */
    @Transactional
    public CyclePublicationUndoService.Result undoPublication(String email, UUID cyclePublicId) {
        UUID companyId = scheduleCycleService.requireCanManage(email);
        DistributedLockService.LockHandle lockHandle = distributedLockService.acquireScheduleCycleLock(companyId, cyclePublicId);
        try {
            ScheduleCycle cycle = scheduleCycleService.getCycle(email, cyclePublicId);
            if (cycle.getStatus() != ScheduleCycleStatus.PUBLICADO) {
                throw new IllegalStateException("Somente a publicacao vigente de um ciclo publicado pode ser desfeita");
            }
            DistributedLockService.LockHandle monthLock = distributedLockService.acquireScheduleGenerationLock(
                    companyId, cycle.getYear(), cycle.getMonth());
            try {
                CyclePublicationUndoService.Result result = cyclePublicationUndoService.undo(
                        cycle, currentUserService.requireCurrentUser(email));
                scheduleCycleRepository.save(cycle);
                return result;
            } finally {
                distributedLockService.release(monthLock);
            }
        } finally {
            distributedLockService.release(lockHandle);
        }
    }

    private ScheduleCycle markPublished(ScheduleCycle cycle, User requester) {
        cycle.setStatus(ScheduleCycleStatus.PUBLICADO);
        cycle.setPublishedAt(OffsetDateTime.now());
        cycle.setPublishedBy(requester);
        return scheduleCycleRepository.save(cycle);
    }

    @Transactional
    public ScheduleCycle rectify(String email, UUID cyclePublicId) {
        UUID companyId = scheduleCycleService.requireCanManage(email);
        DistributedLockService.LockHandle lockHandle = distributedLockService.acquireScheduleCycleLock(companyId, cyclePublicId);
        try {
            ScheduleCycle cycle = scheduleCycleService.getCycle(email, cyclePublicId);
            if (cycle.getStatus() == ScheduleCycleStatus.RETIFICADO) {
                return cycle;
            }
            if (cycle.getStatus() != ScheduleCycleStatus.PUBLICADO) {
                throw new IllegalStateException("Somente ciclos publicados podem entrar em retificacao");
            }

            cycle.setStatus(ScheduleCycleStatus.RETIFICADO);
            cycle.setBusinessVersion(cycle.getBusinessVersion() + 1);
            return scheduleCycleRepository.save(cycle);
        } finally {
            distributedLockService.release(lockHandle);
        }
    }

    @Transactional
    public ScheduleCycle archive(String email, UUID cyclePublicId) {
        UUID companyId = scheduleCycleService.requireCanManage(email);
        DistributedLockService.LockHandle lockHandle = distributedLockService.acquireScheduleCycleLock(companyId, cyclePublicId);
        try {
            ScheduleCycle cycle = scheduleCycleService.getCycle(email, cyclePublicId);
            if (cycle.getStatus() == ScheduleCycleStatus.ARQUIVADO) {
                return cycle;
            }
            if (cycle.getStatus() != ScheduleCycleStatus.PUBLICADO && cycle.getStatus() != ScheduleCycleStatus.RETIFICADO) {
                throw new IllegalStateException("Somente ciclos publicados ou retificados podem ser arquivados");
            }

            User requester = currentUserService.requireCurrentUser(email);
            cycle.setStatus(ScheduleCycleStatus.ARQUIVADO);
            cycle.setArchivedAt(OffsetDateTime.now());
            cycle.setArchivedBy(requester);
            return scheduleCycleRepository.save(cycle);
        } finally {
            distributedLockService.release(lockHandle);
        }
    }
}
