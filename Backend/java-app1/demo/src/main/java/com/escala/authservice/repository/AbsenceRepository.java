package com.escala.authservice.repository;

import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.entity.Absence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AbsenceRepository extends JpaRepository<Absence, UUID> {
    long countByAbsenceDateBetween(LocalDate start, LocalDate end);
    long countByEmployeeCompanyIdAndAbsenceDateBetween(UUID companyId, LocalDate start, LocalDate end);

    @Query("""
            select new com.escala.authservice.core.scheduling.domain.publication.PersonDay(
                absence.employee.id, absence.absenceDate)
            from Absence absence
            where absence.employee.company.id = :companyId
              and absence.employee.id in :employeeIds
              and absence.absenceDate >= :from
              and absence.changedAt > :since
            """)
    List<PersonDay> findDaysChangedSince(
            @Param("companyId") UUID companyId,
            @Param("employeeIds") Collection<UUID> employeeIds,
            @Param("from") LocalDate from,
            @Param("since") OffsetDateTime since
    );
}
