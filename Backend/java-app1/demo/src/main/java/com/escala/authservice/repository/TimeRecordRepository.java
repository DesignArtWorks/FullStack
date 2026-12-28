package com.escala.authservice.repository;

import com.escala.authservice.entity.TimeRecord;
import com.escala.authservice.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.UUID;
import java.util.List;

public interface TimeRecordRepository extends JpaRepository<TimeRecord, UUID> {
    List<TimeRecord> findByUserOrderByRecordTimeDesc(User user);
    List<TimeRecord> findByUserAndRecordTimeBetweenOrderByRecordTimeAsc(User user, OffsetDateTime start, OffsetDateTime end);

    /** Funcionarios com ponto registrado depois do instante. */
    @Query("""
            select distinct employee.id
            from TimeRecord record, Employee employee
            where record.user = employee.user
              and record.company.id = :companyId
              and employee.company.id = :companyId
              and employee.id in :employeeIds
              and record.recordTime > :since
            """)
    List<UUID> findEmployeesWithRecordsSince(
            @Param("companyId") UUID companyId,
            @Param("employeeIds") Collection<UUID> employeeIds,
            @Param("since") OffsetDateTime since
    );
}
