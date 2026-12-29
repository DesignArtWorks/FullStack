package com.escala.authservice.repository;

import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.entity.CyclePublicationStatus;
import com.escala.authservice.entity.ScheduleCyclePublicationItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ScheduleCyclePublicationItemRepository extends JpaRepository<ScheduleCyclePublicationItem, UUID> {
    @Query("""
            select distinct item.employee.id
            from ScheduleCyclePublicationItem item
            where item.publication.id = :publicationId
              and item.company.id = :companyId
            """)
    Set<UUID> findEmployeeIds(@Param("companyId") UUID companyId, @Param("publicationId") UUID publicationId);

    @Query("""
            select new com.escala.authservice.core.scheduling.domain.publication.PersonDay(
                item.employee.id, item.assignmentDate)
            from ScheduleCyclePublicationItem item
            where item.company.id = :companyId
              and item.publication.cycle.id in :cycleIds
              and item.publication.status = :status
              and item.employee.id in :employeeIds
              and item.assignmentDate >= :from
            """)
    List<PersonDay> findDays(
            @Param("companyId") UUID companyId,
            @Param("cycleIds") Collection<UUID> cycleIds,
            @Param("employeeIds") Collection<UUID> employeeIds,
            @Param("from") LocalDate from,
            @Param("status") CyclePublicationStatus status);

    List<ScheduleCyclePublicationItem> findByCompanyIdAndPublicationIdIn(UUID companyId, Collection<UUID> publicationIds);

    @Query("""
            select item
            from ScheduleCyclePublicationItem item
            where item.company.id = :companyId
              and item.employee.id = :employeeId
              and item.publication.id in :publicationIds
            """)
    List<ScheduleCyclePublicationItem> findOfEmployee(
            @Param("companyId") UUID companyId,
            @Param("employeeId") UUID employeeId,
            @Param("publicationIds") Collection<UUID> publicationIds);
}
