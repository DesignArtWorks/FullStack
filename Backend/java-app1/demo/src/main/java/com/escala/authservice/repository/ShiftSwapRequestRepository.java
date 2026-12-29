package com.escala.authservice.repository;

import com.escala.authservice.entity.ShiftSwapRequest;
import com.escala.authservice.entity.SwapStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ShiftSwapRequestRepository extends JpaRepository<ShiftSwapRequest, UUID> {
    boolean existsByOriginalShiftIdAndStatusIn(UUID originalShiftId, java.util.Collection<SwapStatus> statuses);
    @Query("""
            select swap
            from ShiftSwapRequest swap
            join fetch swap.originalShift original
            left join fetch swap.compensationShift
            where swap.requester.company.id = :companyId
              and swap.requester.id in :requesterIds
              and swap.status in :statuses
              and (original.shiftDate >= :from or swap.compensationDate >= :from)
            """)
    List<ShiftSwapRequest> findReversible(
            @Param("companyId") UUID companyId,
            @Param("requesterIds") java.util.Collection<UUID> requesterIds,
            @Param("statuses") java.util.Collection<SwapStatus> statuses,
            @Param("from") java.time.LocalDate from
    );
    long countByStatus(SwapStatus status);
    long countByStatusAndRequesterCompanyId(SwapStatus status, UUID companyId);
    List<ShiftSwapRequest> findByRequesterCompanyIdOrderByCreatedAtDesc(UUID companyId);
    List<ShiftSwapRequest> findByRequesterIdOrderByCreatedAtDesc(UUID requesterId);

    @Query("""
            select swap
            from ShiftSwapRequest swap
            join fetch swap.originalShift
            left join fetch swap.compensationShift
            where swap.requester.company.id = :companyId
              and swap.cancelledByPublication.id = :publicationId
            """)
    List<ShiftSwapRequest> findCancelledByPublication(
            @Param("companyId") UUID companyId, @Param("publicationId") UUID publicationId);

    /** Trocas abertas ou decididas depois do instante, com algum dos dois dias a partir da data. */
    @Query("""
            select swap
            from ShiftSwapRequest swap
            join fetch swap.originalShift original
            where swap.requester.company.id = :companyId
              and swap.requester.id in :requesterIds
              and (original.shiftDate >= :from or swap.compensationDate >= :from)
              and swap.changedAt > :since
            """)
    List<ShiftSwapRequest> findChangedSince(
            @Param("companyId") UUID companyId,
            @Param("requesterIds") java.util.Collection<UUID> requesterIds,
            @Param("from") java.time.LocalDate from,
            @Param("since") java.time.OffsetDateTime since
    );

    @Query("""
            select swap.originalShift.id
            from ShiftSwapRequest swap
            where swap.originalShift.id in :shiftIds
              and swap.status in :statuses
            """)
    java.util.Set<UUID> findOriginalShiftIds(
            @Param("shiftIds") java.util.Collection<UUID> shiftIds,
            @Param("statuses") java.util.Collection<SwapStatus> statuses);
}
