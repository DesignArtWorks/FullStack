package com.escala.authservice.service;

import com.escala.authservice.core.scheduling.domain.publication.CurrentShift;
import com.escala.authservice.core.scheduling.domain.publication.CurrentSwap;
import com.escala.authservice.core.scheduling.domain.publication.CyclePublicationPlanner;
import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.core.scheduling.domain.publication.PlannedDay;
import com.escala.authservice.core.scheduling.domain.publication.PublicationPlan;
import com.escala.authservice.core.scheduling.domain.publication.PublicationReference;
import com.escala.authservice.core.scheduling.port.out.CyclePublicationPort;
import com.escala.authservice.dto.scheduling.CyclePublicationPreviewResponse;
import com.escala.authservice.dto.scheduling.CyclePublicationPreviewResponse.Loss;
import com.escala.authservice.dto.scheduling.CyclePublicationPreviewResponse.LossType;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCycleAssignment;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.Sector;
import com.escala.authservice.entity.User;
import com.escala.authservice.entity.WorkMode;
import com.escala.authservice.repository.EmployeeRepository;
import com.escala.authservice.repository.ScheduleCycleAssignmentRepository;
import com.escala.authservice.repository.WorkShiftRepository;
import com.escala.authservice.scheduling.domain.enums.PadraoEscala;
import com.escala.authservice.scheduling.domain.policy.JornadaPlanejada;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Grava a escala diaria a partir do ciclo mensal (184-ciclo-escala-diaria, US1).
 * Roda na transacao da publicacao: ciclo, turnos, trocas, copia e auditoria valem juntos ou nada muda.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CycleShiftPublicationService {
    private static final int MAX_LISTED_LOSSES = 20;

    private final CyclePublicationPlanner planner;
    private final CyclePublicationPort publicationPort;
    private final ScheduleCycleAssignmentRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final WorkShiftRepository workShiftRepository;
    private final PolicyService policyService;
    private final AuditLogService auditLogService;
    private final Clock clock;

    @Value("${application.scheduling.cycle-shift-sync-enabled:true}")
    private boolean enabled = true;

    public boolean isEnabled() {
        return enabled;
    }

    @Transactional(readOnly = true)
    public Optional<ScheduleCyclePublication> findCurrent(ScheduleCycle cycle) {
        return publicationPort.findCurrent(cycle);
    }

    /** Calcula o que a publicacao faria, com as mesmas recusas, sem gravar. A lotacao so e conferida ao publicar. */
    @Transactional(readOnly = true)
    public CyclePublicationPreviewResponse preview(ScheduleCycle cycle, User requester) {
        LocalDate today = LocalDate.now(clock.withZone(ZoneId.of(cycle.getTimezone())));
        if (!enabled) {
            return new CyclePublicationPreviewResponse(
                    null, false, cycle.getBusinessVersion(), today, 0, 0, 0, 0, 0, List.of(), 0);
        }
        Calculation calculation = calculate(cycle, requester);
        PublicationPlan plan = calculation.plan();
        List<Loss> losses = losses(cycle, calculation);
        return new CyclePublicationPreviewResponse(
                calculation.reference(),
                true,
                cycle.getBusinessVersion(),
                calculation.today(),
                plan.shiftsToCreate().size(),
                plan.shiftsToCancel().size(),
                (int) losses.stream().filter(loss -> loss.type() != LossType.SWAP).count(),
                plan.swapsToCancel().size(),
                plan.swapsKept().size(),
                losses.stream().limit(MAX_LISTED_LOSSES).toList(),
                Math.max(0, losses.size() - MAX_LISTED_LOSSES));
    }

    /** @param previewReference referencia da previa confirmada; nula para publicar sem conferir mudancas */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publishShifts(ScheduleCycle cycle, User requester, String previewReference) {
        if (!enabled) {
            return;
        }
        long startedAt = System.nanoTime();
        Calculation calculation = calculate(cycle, requester);
        if (previewReference != null && !previewReference.equals(calculation.reference())) {
            throw new PublicationPreviewStaleException();
        }

        ScheduleCyclePublication publication = publicationPort.apply(
                cycle, requester, calculation.today(), calculation.assignments(), calculation.plan());
        requireSectorSeats(
                cycle.getCompany().getId(), calculation.plan(), calculation.swaps(), calculation.employees());

        String summary = "versao=" + publication.getBusinessVersion()
                + "; desde=" + publication.getEffectiveFrom()
                + "; turnos criados=" + publication.getCreatedShifts()
                + "; turnos cancelados=" + publication.getCancelledShifts()
                + "; trocas desfeitas=" + publication.getCancelledSwaps()
                + "; trocas mantidas=" + publication.getKeptSwaps();
        auditLogService.record(
                requester.getEmail(), "SCHEDULE_CYCLE_PUBLISHED", "ScheduleCycle", cycle.getPublicId(), summary);
        log.info("event=schedule_cycle_published cycle={} created={} cancelled={} swapsCancelled={} swapsKept={} durationMs={}",
                cycle.getPublicId(), publication.getCreatedShifts(), publication.getCancelledShifts(),
                publication.getCancelledSwaps(), publication.getKeptSwaps(), (System.nanoTime() - startedAt) / 1_000_000);
    }

    private record Calculation(
            LocalDate today,
            List<ScheduleCycleAssignment> assignments,
            Map<UUID, Employee> employees,
            List<CurrentSwap> swaps,
            PublicationPlan plan,
            String reference
    ) {
    }

    private Calculation calculate(ScheduleCycle cycle, User requester) {
        UUID companyId = cycle.getCompany().getId();
        LocalDateTime now = LocalDateTime.now(clock.withZone(ZoneId.of(cycle.getTimezone())));
        LocalDate today = now.toLocalDate();
        YearMonth month = YearMonth.of(cycle.getYear(), cycle.getMonth());

        List<ScheduleCycleAssignment> assignments =
                assignmentRepository.findByCycleIdOrderByAssignmentDateAscEmployeeFullNameAsc(cycle.getId());
        List<PlannedDay> days = assignments.stream().map(assignment -> toPlannedDay(cycle, assignment)).toList();
        Map<UUID, Employee> employees = reachedEmployees(cycle, assignments);
        employees.values().forEach(employee -> policyService.requireCanAccessEmployee(requester, employee));

        Set<UUID> otherCycles = publicationPort.otherLiveCycles(cycle);
        requireNoOverlap(companyId, assignments, otherCycles, employees, today);

        List<CurrentSwap> swaps = publicationPort.reversibleSwaps(companyId, employees.keySet(), today);
        List<CurrentShift> surroundingShifts = surroundingShifts(companyId, employees.keySet(), month, swaps);
        PublicationPlan plan = planner.plan(
                month, now, employees.keySet(), days, surroundingShifts, swaps, otherCycles);

        requireNone(plan.conflicts(), employees, "Pessoas com turno de outro ciclo publicado no mesmo dia");
        requireNone(plan.shiftsToCreate().stream().filter(PlannedDay::missingTime).toList(), employees,
                "Defina o horario padrao do ciclo ou o horario destes dias de trabalho");
        requireNone(plan.shiftsToCreate().stream().filter(day -> !employees.get(day.employeeId()).isActive()).toList(),
                employees, "Remova do ciclo as pessoas inativas");
        requireLaborRules(plan, surroundingShifts, swaps, employees);

        return new Calculation(today, assignments, employees, swaps, plan,
                reference(cycle, today, assignments, days, surroundingShifts, swaps, plan));
    }

    private static String reference(
            ScheduleCycle cycle, LocalDate today, List<ScheduleCycleAssignment> assignments, List<PlannedDay> days,
            List<CurrentShift> shifts, List<CurrentSwap> swaps, PublicationPlan plan) {
        List<String> cycleDays = new ArrayList<>();
        for (int i = 0; i < days.size(); i++) {
            cycleDays.add(assignments.get(i).getLegendCode() + "|" + days.get(i));
        }
        List<String> cancelled = Stream.concat(
                        shifts.stream(), swaps.stream().map(CurrentSwap::compensation).filter(Objects::nonNull))
                .filter(shift -> plan.shiftsToCancel().contains(shift.id()))
                .map(shift -> shift.id() + "|" + shift.version())
                .distinct()
                .toList();
        List<String> reversedSwaps = swaps.stream()
                .filter(swap -> plan.swapsToCancel().contains(swap.id()))
                .map(swap -> swap.id() + "|" + swap.status())
                .toList();
        return PublicationReference.of(
                cycle.getBusinessVersion(), today, cycleDays, cancelled, reversedSwaps, plan);
    }

    /** Ajustes manuais e trocas que a publicacao desfaz, por data. */
    private List<Loss> losses(ScheduleCycle cycle, Calculation calculation) {
        PublicationPlan plan = calculation.plan();
        Set<UUID> compensations = calculation.swaps().stream()
                .map(CurrentSwap::compensation).filter(Objects::nonNull).map(CurrentShift::id).collect(Collectors.toSet());
        Set<UUID> replaced = new HashSet<>(plan.shiftsToCancel());
        replaced.removeAll(compensations);
        List<Loss> losses = new ArrayList<>();
        workShiftRepository.findAllById(publicationPort.editedShifts(cycle.getCompany().getId(), replaced))
                .forEach(shift -> losses.add(loss(LossType.EDIT, shift.getEmployee(), shift.getShiftDate())));

        Set<PersonDay> created = plan.shiftsToCreate().stream()
                .map(day -> new PersonDay(day.employeeId(), day.date())).collect(Collectors.toSet());
        publicationPort.findCurrent(cycle)
                .map(current -> publicationPort.manuallyRemovedDays(current, calculation.today()))
                .orElse(Set.of()).stream()
                .filter(created::contains)
                .filter(day -> losses.stream().noneMatch(loss -> loss.date().equals(day.date())
                        && loss.employeeId().equals(calculation.employees().get(day.employeeId()).getPublicId())))
                .toList()
                .forEach(day -> losses.add(
                        loss(LossType.REMOVAL, calculation.employees().get(day.employeeId()), day.date())));

        calculation.swaps().stream()
                .filter(swap -> plan.swapsToCancel().contains(swap.id()))
                .map(CurrentSwap::original)
                .forEach(shift -> losses.add(
                        loss(LossType.SWAP, calculation.employees().get(shift.employeeId()), shift.date())));
        losses.sort(Comparator.comparing(Loss::date).thenComparing(Loss::employeeName).thenComparing(Loss::type));
        return losses;
    }

    private static Loss loss(LossType type, Employee employee, LocalDate date) {
        return new Loss(type, employee.getPublicId(), employee.getFullName(), date);
    }

    private PlannedDay toPlannedDay(ScheduleCycle cycle, ScheduleCycleAssignment assignment) {
        return new PlannedDay(
                assignment.getEmployee().getId(),
                assignment.getAssignmentDate(),
                "WORKED".equals(assignment.getLegendImpact()),
                assignment.getStartTime() != null ? assignment.getStartTime() : cycle.getDefaultStartTime(),
                assignment.getEndTime() != null ? assignment.getEndTime() : cycle.getDefaultEndTime(),
                WorkMode.valueOf(assignment.getModality().name())
        );
    }

    /** Pessoas do ciclo e as que estavam na versao publicada antes, para tirar o turno de quem saiu. */
    private Map<UUID, Employee> reachedEmployees(ScheduleCycle cycle, List<ScheduleCycleAssignment> assignments) {
        Set<UUID> ids = new LinkedHashSet<>();
        assignments.forEach(assignment -> ids.add(assignment.getEmployee().getId()));
        publicationPort.findCurrent(cycle).map(publicationPort::employeesOf).ifPresent(ids::addAll);
        Map<UUID, Employee> employees = employeeRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Employee::getId, Function.identity()));
        boolean foreignEmployee = employees.values().stream().anyMatch(employee ->
                employee.getCompany() == null || !Objects.equals(employee.getCompany().getId(), cycle.getCompany().getId()));
        if (foreignEmployee || employees.size() != ids.size()) {
            throw new IllegalStateException("O ciclo tem pessoas que nao pertencem a empresa");
        }
        return employees;
    }

    private void requireNoOverlap(
            UUID companyId, List<ScheduleCycleAssignment> assignments, Set<UUID> otherCycles,
            Map<UUID, Employee> employees, LocalDate today) {
        Set<PersonDay> otherDays = publicationPort.publishedDays(companyId, otherCycles, employees.keySet(), today);
        List<String> problems = assignments.stream()
                .filter(assignment -> otherDays.contains(
                        new PersonDay(assignment.getEmployee().getId(), assignment.getAssignmentDate())))
                .map(assignment -> PublicationChecks.describe(assignment.getEmployee(), assignment.getAssignmentDate()))
                .toList();
        PublicationChecks.refuse("Pessoas ja escaladas em outro ciclo publicado no mesmo dia", problems);
    }

    /** Meses do ciclo e dos turnos que uma troca desfeita pode devolver, com margem para os limites semanais. */
    private List<CurrentShift> surroundingShifts(
            UUID companyId, Set<UUID> employeeIds, YearMonth month, List<CurrentSwap> swaps) {
        YearMonth first = month;
        YearMonth last = month;
        for (CurrentSwap swap : swaps) {
            YearMonth original = YearMonth.from(swap.original().date());
            first = original.isBefore(first) ? original : first;
            last = original.isAfter(last) ? original : last;
        }
        return publicationPort.activeShifts(
                companyId,
                employeeIds,
                first.atDay(1).minusDays(PublicationChecks.LABOR_RULE_WINDOW_DAYS),
                last.atEndOfMonth().plusDays(PublicationChecks.LABOR_RULE_WINDOW_DAYS));
    }

    private static List<CurrentShift> restoredShifts(PublicationPlan plan, List<CurrentSwap> swaps) {
        return swaps.stream()
                .map(CurrentSwap::original)
                .filter(shift -> plan.shiftsToRestore().contains(shift.id()))
                .toList();
    }

    private void requireNone(List<PlannedDay> days, Map<UUID, Employee> employees, String message) {
        PublicationChecks.refuse(message, days.stream().map(day -> PublicationChecks.describe(employees.get(day.employeeId()), day.date())).toList());
    }

    /** Valida os turnos novos e os devolvidos por trocas desfeitas contra a escala que resulta da publicacao (FR-010). */
    private static void requireLaborRules(
            PublicationPlan plan, List<CurrentShift> currentShifts, List<CurrentSwap> swaps, Map<UUID, Employee> employees) {
        List<JornadaPlanejada> unchanged = currentShifts.stream()
                .filter(shift -> !plan.shiftsToCancel().contains(shift.id()))
                .map(PublicationChecks::toJornada)
                .toList();
        List<JornadaPlanejada> changed = Stream.concat(
                plan.shiftsToCreate().stream().map(day -> new JornadaPlanejada(
                        day.employeeId(), day.date(), day.startTime(), day.endTime(), PadraoEscala.COMUM)),
                restoredShifts(plan, swaps).stream().map(PublicationChecks::toJornada)
        ).toList();
        PublicationChecks.requireLaborRules(unchanged, changed, employees);
    }

    /** Mesma lotacao presencial da escala diaria, conferida no resultado final. */
    private void requireSectorSeats(
            UUID companyId, PublicationPlan plan, List<CurrentSwap> swaps, Map<UUID, Employee> employees) {
        Map<UUID, Sector> limitedSectors = new HashMap<>();
        Set<LocalDate> dates = new TreeSet<>();
        Set<String> changedDays = new HashSet<>();
        Stream<PersonDay> onSite = Stream.concat(
                plan.shiftsToCreate().stream()
                        .filter(day -> day.workMode() == WorkMode.PRESENCIAL)
                        .map(day -> new PersonDay(day.employeeId(), day.date())),
                restoredShifts(plan, swaps).stream().map(shift -> new PersonDay(shift.employeeId(), shift.date())));
        onSite.forEach(day -> {
            Sector sector = employees.get(day.employeeId()).getSector();
            if (sector != null && sector.getMaxSeats() != null && sector.getMaxSeats() > 0) {
                limitedSectors.put(sector.getId(), sector);
                dates.add(day.date());
                changedDays.add(sector.getId() + "|" + day.date());
            }
        });
        if (limitedSectors.isEmpty()) {
            return;
        }
        List<String> problems = workShiftRepository
                .countPresentialBySectorAndDate(companyId, limitedSectors.keySet(), Collections.min(dates), Collections.max(dates)).stream()
                .filter(row -> changedDays.contains(row[0] + "|" + row[1]))
                .filter(row -> ((Number) row[2]).longValue() > limitedSectors.get((UUID) row[0]).getMaxSeats())
                .map(row -> limitedSectors.get((UUID) row[0]).getName() + " em " + PublicationChecks.format((LocalDate) row[1]))
                .toList();
        PublicationChecks.refuse("Lotacao presencial do setor excedida", problems);
    }
}
