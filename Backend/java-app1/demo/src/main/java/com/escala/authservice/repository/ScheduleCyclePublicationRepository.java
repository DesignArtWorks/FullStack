package com.escala.authservice.repository;

import com.escala.authservice.entity.CyclePublicationStatus;
import com.escala.authservice.entity.ScheduleCyclePublication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ScheduleCyclePublicationRepository extends JpaRepository<ScheduleCyclePublication, UUID> {
    Optional<ScheduleCyclePublication> findByCompanyIdAndCycleIdAndStatus(
            UUID companyId, UUID cycleId, CyclePublicationStatus status);

    @Query("""
            select publication.cycle.id
            from ScheduleCyclePublication publication
            where publication.company.id = :companyId
              and publication.cycle.id in :cycleIds
              and publication.status = :status
            """)
    Set<UUID> findCycleIds(
            @Param("companyId") UUID companyId,
            @Param("cycleIds") Collection<UUID> cycleIds,
            @Param("status") CyclePublicationStatus status);
}
