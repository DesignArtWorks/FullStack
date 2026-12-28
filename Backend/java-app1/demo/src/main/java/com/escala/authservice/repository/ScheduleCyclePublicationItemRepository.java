package com.escala.authservice.repository;

import com.escala.authservice.entity.ScheduleCyclePublicationItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}
