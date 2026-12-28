package com.escala.authservice.repository;

import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCycleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ScheduleCycleRepository extends JpaRepository<ScheduleCycle, UUID> {
    @Query("""
            select cycle
            from ScheduleCycle cycle
            where cycle.company.id = :companyId
              and cycle.publicId = :publicId
            """)
    Optional<ScheduleCycle> findByCompanyIdAndPublicId(
            @Param("companyId") UUID companyId,
            @Param("publicId") UUID publicId
    );

    @Query("""
            select cycle
            from ScheduleCycle cycle
            where cycle.company.id = :companyId
              and ((:unitId is null and cycle.unitId is null) or cycle.unitId = :unitId)
              and cycle.year = :year
              and cycle.month = :month
              and cycle.status <> :archivedStatus
            """)
    Optional<ScheduleCycle> findActiveForPeriod(
            @Param("companyId") UUID companyId,
            @Param("unitId") UUID unitId,
            @Param("year") int year,
            @Param("month") int month,
            @Param("archivedStatus") ScheduleCycleStatus archivedStatus
    );

    @Query("""
            select cycle
            from ScheduleCycle cycle
            where cycle.company.id = :companyId
            order by cycle.year desc, cycle.month desc
            """)
    java.util.List<ScheduleCycle> findAllByCompanyId(@Param("companyId") java.util.UUID companyId);

    java.util.List<ScheduleCycle> findByCompanyIdAndYearAndMonthAndStatusIn(
            UUID companyId, int year, int month, java.util.Collection<ScheduleCycleStatus> statuses);

    boolean existsByCompanyIdAndYearAndMonthAndStatusIn(
            UUID companyId, int year, int month, java.util.Collection<ScheduleCycleStatus> statuses);
}
