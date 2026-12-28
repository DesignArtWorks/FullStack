package com.escala.authservice.repository;

import com.escala.authservice.entity.CyclePublicationStatus;
import com.escala.authservice.entity.ScheduleCyclePublication;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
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

    @EntityGraph(attributePaths = "publishedBy")
    Optional<ScheduleCyclePublication> findFirstByCompanyIdAndCycleIdAndStatusOrderByBusinessVersionDesc(
            UUID companyId, UUID cycleId, CyclePublicationStatus status);

    /** Relogio do banco, o mesmo que marca a ultima alteracao de turnos, trocas e faltas. */
    @Query(value = "select clock_timestamp()", nativeQuery = true)
    Instant databaseNow();

    @Query("""
            select max(publication.businessVersion)
            from ScheduleCyclePublication publication
            where publication.company.id = :companyId
              and publication.cycle.id = :cycleId
            """)
    Integer findLastVersion(@Param("companyId") UUID companyId, @Param("cycleId") UUID cycleId);

    /** Versoes que valeram em algum dia destes meses. Meses no formato ano * 12 + mes. */
    @Query("""
            select publication
            from ScheduleCyclePublication publication
            join fetch publication.cycle cycle
            where publication.company.id = :companyId
              and publication.status <> com.escala.authservice.entity.CyclePublicationStatus.UNDONE
              and cycle.year * 12 + cycle.month between :firstMonth and :lastMonth
            """)
    List<ScheduleCyclePublication> findPublishedInMonths(
            @Param("companyId") UUID companyId,
            @Param("firstMonth") int firstMonth,
            @Param("lastMonth") int lastMonth);
}
