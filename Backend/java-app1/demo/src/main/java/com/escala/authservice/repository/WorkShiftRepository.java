package com.escala.authservice.repository;

import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.entity.WorkShift;
import com.escala.authservice.entity.WorkMode;
import com.escala.authservice.entity.ShiftStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.List;

/**
 * As listagens omitem turnos substituidos pela publicacao de um ciclo, que ficam so no historico.
 * Turnos cancelados a mao continuam visiveis. As contagens de lotacao ignoram qualquer cancelado.
 */
public interface WorkShiftRepository extends JpaRepository<WorkShift, UUID> {
    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.company.id = ?1
              and ws.shiftDate between ?2 and ?3
              and ws.cancelledByPublication is null
            order by ws.shiftDate asc, ws.startTime asc
            """)
    List<WorkShift> findByEmployeeCompanyIdAndShiftDateBetweenOrderByShiftDateAscStartTimeAsc(UUID companyId, LocalDate start, LocalDate end);
    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.company.id = ?1
              and ws.employee.sector.id in ?2
              and ws.shiftDate between ?3 and ?4
              and ws.cancelledByPublication is null
            order by ws.shiftDate asc, ws.startTime asc
            """)
    List<WorkShift> findByEmployeeCompanyIdAndEmployeeSectorIdInAndShiftDateBetweenOrderByShiftDateAscStartTimeAsc(UUID companyId, List<UUID> sectorIds, LocalDate start, LocalDate end);
    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.id = ?1
              and ws.employee.company.id = ?2
              and ws.shiftDate between ?3 and ?4
              and ws.cancelledByPublication is null
            order by ws.shiftDate asc, ws.startTime asc
            """)
    List<WorkShift> findByEmployeeIdAndEmployeeCompanyIdAndShiftDateBetweenOrderByShiftDateAscStartTimeAsc(UUID employeeId, UUID companyId, LocalDate start, LocalDate end);
    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.company.id = :companyId
              and ws.shiftDate between :start and :end
              and ws.cancelledByPublication is null
              and (:employeeId is null or ws.employee.id = :employeeId)
              and (:sectorId is null or ws.employee.sector.id = :sectorId)
              and (:projectId is null or ws.employee.project.id = :projectId)
            order by ws.shiftDate asc, ws.startTime asc
            """)
    List<WorkShift> findEscalas(
            @Param("companyId") UUID companyId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end,
            @Param("employeeId") UUID employeeId,
            @Param("sectorId") UUID sectorId,
            @Param("projectId") UUID projectId
    );

    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.id = :employeeId
              and ws.employee.company.id = :companyId
              and ws.shiftDate between :start and :end
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
              and (:ignoredShiftId is null or ws.id <> :ignoredShiftId)
            order by ws.shiftDate asc, ws.startTime asc
            """)
    List<WorkShift> findRelatedActiveShiftsForLaborRules(
            @Param("employeeId") UUID employeeId,
            @Param("companyId") UUID companyId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end,
            @Param("ignoredShiftId") UUID ignoredShiftId
    );

    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.id in :employeeIds
              and ws.employee.company.id = :companyId
              and ws.shiftDate between :start and :end
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            order by ws.shiftDate asc, ws.startTime asc
            """)
    List<WorkShift> findRelatedActiveShiftsForLaborRulesInBatch(
            @Param("employeeIds") List<UUID> employeeIds,
            @Param("companyId") UUID companyId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );

    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.company.id = ?1
              and ws.shiftDate = ?2
              and ws.cancelledByPublication is null
            order by ws.startTime asc
            """)
    List<WorkShift> findByEmployeeCompanyIdAndShiftDateOrderByStartTimeAsc(UUID companyId, LocalDate shiftDate);
    @Query("""
            select ws
            from WorkShift ws
            where ws.employee.id = ?1
              and ws.employee.company.id = ?2
              and ws.shiftDate = ?3
              and ws.cancelledByPublication is null
            order by ws.startTime asc
            """)
    List<WorkShift> findByEmployeeIdAndEmployeeCompanyIdAndShiftDateOrderByStartTimeAsc(UUID employeeId, UUID companyId, LocalDate shiftDate);
    boolean existsByEmployeeIdAndShiftDate(UUID employeeId, LocalDate shiftDate);
    boolean existsByEmployeeIdAndShiftDateAndStatusNot(UUID employeeId, LocalDate shiftDate, ShiftStatus status);
    @Query("""
            select count(ws)
            from WorkShift ws
            where ws.employee.company.id = ?1
              and ws.shiftDate between ?2 and ?3
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            """)
    long countByEmployeeCompanyIdAndShiftDateBetween(UUID companyId, LocalDate start, LocalDate end);
    @Query("""
            select count(ws)
            from WorkShift ws
            where ws.employee.company.id = ?1
              and ws.shiftDate = ?2
              and ws.workMode = ?3
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            """)
    long countByEmployeeCompanyIdAndShiftDateAndWorkMode(UUID companyId, LocalDate shiftDate, WorkMode workMode);

    @Query("""
            select ws.shiftDate, count(ws)
            from WorkShift ws
            where ws.employee.company.id = :companyId
              and ws.shiftDate between :start and :end
              and ws.workMode = :workMode
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            group by ws.shiftDate
            """)
    List<Object[]> countByEmployeeCompanyIdAndShiftDateBetweenAndWorkModeGroupByShiftDate(
            @Param("companyId") UUID companyId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end,
            @Param("workMode") WorkMode workMode
    );

    @Query("""
            select count(ws)
            from WorkShift ws
            where ws.employee.company.id = ?1
              and ws.shiftDate = ?2
              and ws.workMode = ?3
              and ws.employee.sector.id = ?4
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            """)
    long countByEmployeeCompanyIdAndShiftDateAndWorkModeAndEmployeeSectorId(UUID companyId, LocalDate shiftDate, WorkMode workMode, UUID sectorId);
    @Query("""
            select count(ws)
            from WorkShift ws
            where ws.employee.company.id = ?1
              and ws.shiftDate = ?2
              and ws.workMode = ?3
              and ws.employee.sector.id = ?4
              and ws.id <> ?5
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            """)
    long countByEmployeeCompanyIdAndShiftDateAndWorkModeAndEmployeeSectorIdAndIdNot(UUID companyId, LocalDate shiftDate, WorkMode workMode, UUID sectorId, UUID id);

    @Query("""
            select ws
            from WorkShift ws
            join fetch ws.employee
            where ws.employee.company.id = :companyId
              and ws.employee.id in :employeeIds
              and ws.shiftDate between :start and :end
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            """)
    List<WorkShift> findActiveForPublication(
            @Param("companyId") UUID companyId,
            @Param("employeeIds") java.util.Collection<UUID> employeeIds,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );

    /** Presenciais ativos por setor e dia, para conferir a lotacao do resultado final da publicacao. */
    @Query("""
            select ws.employee.sector.id, ws.shiftDate, count(ws)
            from WorkShift ws
            where ws.employee.company.id = :companyId
              and ws.employee.sector.id in :sectorIds
              and ws.shiftDate between :start and :end
              and ws.workMode = com.escala.authservice.entity.WorkMode.PRESENCIAL
              and ws.status <> com.escala.authservice.entity.ShiftStatus.CANCELLED
            group by ws.employee.sector.id, ws.shiftDate
            """)
    List<Object[]> countPresentialBySectorAndDate(
            @Param("companyId") UUID companyId,
            @Param("sectorIds") java.util.Collection<UUID> sectorIds,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );

    @Query("""
            select ws
            from WorkShift ws
            join fetch ws.employee
            where ws.employee.company.id = :companyId
              and ws.cyclePublication.id = :publicationId
            """)
    List<WorkShift> findCreatedByPublication(
            @Param("companyId") UUID companyId, @Param("publicationId") UUID publicationId);

    /** Exclui os turnos da propria publicacao, que so ficam cancelados por ela quando e desfeita. */
    @Query("""
            select ws
            from WorkShift ws
            join fetch ws.employee
            where ws.employee.company.id = :companyId
              and ws.cancelledByPublication.id = :publicationId
              and (ws.cyclePublication is null or ws.cyclePublication.id <> :publicationId)
            """)
    List<WorkShift> findCancelledByPublication(
            @Param("companyId") UUID companyId, @Param("publicationId") UUID publicationId);

    @Query("""
            select new com.escala.authservice.core.scheduling.domain.publication.PersonDay(ws.employee.id, ws.shiftDate)
            from WorkShift ws
            where ws.employee.company.id = :companyId
              and ws.employee.id in :employeeIds
              and ws.shiftDate >= :from
              and ws.changedAt > :since
            """)
    List<PersonDay> findDaysChangedSince(
            @Param("companyId") UUID companyId,
            @Param("employeeIds") java.util.Collection<UUID> employeeIds,
            @Param("from") LocalDate from,
            @Param("since") OffsetDateTime since
    );
}
