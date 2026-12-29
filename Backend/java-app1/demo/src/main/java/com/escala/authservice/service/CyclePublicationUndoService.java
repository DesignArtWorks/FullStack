package com.escala.authservice.service;

import com.escala.authservice.core.scheduling.domain.publication.CurrentShift;
import com.escala.authservice.core.scheduling.domain.publication.CurrentSwap;
import com.escala.authservice.core.scheduling.domain.publication.CyclePublicationUndoPlanner;
import com.escala.authservice.core.scheduling.domain.publication.LaterChange;
import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.core.scheduling.domain.publication.UndoPlan;
import com.escala.authservice.core.scheduling.port.out.CyclePublicationPort;
import com.escala.authservice.dto.scheduling.CyclePublicationUndoResponse.UnchangedDay;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.ScheduleCycleStatus;
import com.escala.authservice.entity.User;
import com.escala.authservice.repository.EmployeeRepository;
import com.escala.authservice.scheduling.domain.policy.JornadaPlanejada;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Volta ao estado anterior a uma publicacao com defeito (184-ciclo-escala-diaria, Recuperacao).
 * Tudo vale junto na transacao de quem chama, ou nada muda e os motivos sao listados.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CyclePublicationUndoService {
    private static final int MAX_LISTED_DAYS = 50;
    private static final String REFUSED = "A publicacao nao pode ser desfeita. Corrija por retificacao. ";

    private final CyclePublicationUndoPlanner planner;
    private final CyclePublicationPort publicationPort;
    private final EmployeeRepository employeeRepository;
    private final PolicyService policyService;
    private final AuditLogService auditLogService;
    private final Clock clock;

    public record Result(
            ScheduleCycle cycle,
            int undoneVersion,
            int cancelledShifts,
            int restoredShifts,
            int restoredSwaps,
            List<UnchangedDay> unchangedDays,
            int unlistedUnchangedDays
    ) {
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Result undo(ScheduleCycle cycle, User requester) {
        ScheduleCyclePublication publication = publicationPort.findCurrent(cycle)
                .filter(current -> current.getBusinessVersion() == cycle.getBusinessVersion())
                .orElseThrow(() -> new IllegalStateException(
                        REFUSED + "Esta versao nao gravou a escala diaria."));
        if (publication.getAppliedAt() == null) {
            throw new IllegalStateException(REFUSED + "Esta versao e anterior ao recurso de desfazer.");
        }
        ScheduleCyclePublication previous = publicationPort.findPrevious(cycle).orElse(null);
        ZoneId zone = ZoneId.of(cycle.getTimezone());
        LocalDateTime now = LocalDateTime.now(clock.withZone(zone));
        LocalDate today = now.toLocalDate();
        YearMonth month = YearMonth.of(cycle.getYear(), cycle.getMonth());

        List<CurrentShift> created = publicationPort.shiftsCreatedBy(publication);
        List<CurrentShift> cancelled = publicationPort.shiftsCancelledBy(publication);
        List<CurrentSwap> swaps = publicationPort.swapsCancelledBy(publication);
        Map<UUID, Employee> employees = reachedEmployees(cycle, publication, previous, created, cancelled, swaps);
        employees.values().forEach(employee -> policyService.requireCanAccessEmployee(requester, employee));

        List<LaterChange> changes = publicationPort.changesSince(
                publication, employees.keySet(), today, today.atStartOfDay(zone).toOffsetDateTime());
        UndoPlan plan = planner.plan(
                month, now, publicationPort.workDaysOf(publication), created, cancelled, swaps, changes);
        requireNoLaterChange(plan, employees);
        List<CurrentShift> restored = cancelled.stream()
                .filter(shift -> plan.shiftsToRestore().contains(shift.id()))
                .toList();
        requireRestorable(cycle, previous, plan, restored, changes, employees, month, today);

        publicationPort.undo(publication, previous, plan);
        int undoneVersion = publication.getBusinessVersion();
        cycle.setBusinessVersion(publicationPort.nextVersion(cycle));
        cycle.setStatus(previous == null ? ScheduleCycleStatus.RASCUNHO : ScheduleCycleStatus.RETIFICADO);
        cycle.setPublishedAt(previous == null ? null : previous.getPublishedAt());
        cycle.setPublishedBy(previous == null ? null : previous.getPublishedBy());

        Result result = new Result(
                cycle,
                undoneVersion,
                plan.shiftsToCancel().size() + plan.shiftsToCancelAgain().size(),
                plan.shiftsToRestore().size(),
                plan.swapsToRestore().size(),
                plan.keptDays().stream().limit(MAX_LISTED_DAYS).map(day -> unchangedDay(employees, day)).toList(),
                Math.max(0, plan.keptDays().size() - MAX_LISTED_DAYS));
        auditLogService.record(
                requester.getEmail(), "SCHEDULE_CYCLE_PUBLICATION_UNDONE", "ScheduleCycle", cycle.getPublicId(),
                "versao=" + undoneVersion
                        + "; versao vigente=" + (previous == null ? "nenhuma" : previous.getBusinessVersion())
                        + "; turnos cancelados=" + result.cancelledShifts()
                        + "; turnos devolvidos=" + result.restoredShifts()
                        + "; trocas devolvidas=" + result.restoredSwaps()
                        + "; dias mantidos=" + plan.keptDays().size());
        log.info("event=schedule_cycle_publication_undone cycle={} version={} cancelled={} restored={} swapsRestored={} daysKept={}",
                cycle.getPublicId(), undoneVersion, result.cancelledShifts(), result.restoredShifts(),
                result.restoredSwaps(), plan.keptDays().size());
        return result;
    }

    private Map<UUID, Employee> reachedEmployees(
            ScheduleCycle cycle, ScheduleCyclePublication publication, ScheduleCyclePublication previous,
            List<CurrentShift> created, List<CurrentShift> cancelled, List<CurrentSwap> swaps) {
        Set<UUID> ids = new LinkedHashSet<>(publicationPort.employeesOf(publication));
        if (previous != null) {
            ids.addAll(publicationPort.employeesOf(previous));
        }
        Stream.of(created.stream(), cancelled.stream(), swaps.stream().map(CurrentSwap::original))
                .flatMap(Function.identity())
                .forEach(shift -> ids.add(shift.employeeId()));
        Map<UUID, Employee> employees = employeeRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Employee::getId, Function.identity()));
        boolean foreignEmployee = employees.values().stream().anyMatch(employee -> employee.getCompany() == null
                || !Objects.equals(employee.getCompany().getId(), cycle.getCompany().getId()));
        if (foreignEmployee || employees.size() != ids.size()) {
            throw new IllegalStateException(REFUSED + "Ha pessoas que nao pertencem mais a empresa.");
        }
        return employees;
    }

    private static void requireNoLaterChange(UndoPlan plan, Map<UUID, Employee> employees) {
        PublicationChecks.refuse(REFUSED + "Houve mudancas depois dela", plan.laterChanges().stream()
                .map(change -> PublicationChecks.describe(employees.get(change.employeeId()), change.date())
                        + ", " + change.kind().label())
                .toList());
        PublicationChecks.refuse(REFUSED + "Ha trocas com um dia que ja passou ou comecou",
                plan.startedSwapDays().stream()
                        .map(day -> PublicationChecks.describe(employees.get(day.employeeId()), day.date()))
                        .toList());
    }

    /** O estado anterior precisa continuar valido: pessoas ativas, dias livres e descanso respeitado. */
    private void requireRestorable(
            ScheduleCycle cycle, ScheduleCyclePublication previous, UndoPlan plan, List<CurrentShift> restored,
            List<LaterChange> changes, Map<UUID, Employee> employees, YearMonth month, LocalDate today) {
        PublicationChecks.refuse(REFUSED + "Ha pessoas inativas com turno a devolver", restored.stream()
                .map(shift -> employees.get(shift.employeeId()))
                .filter(employee -> !employee.isActive())
                .map(Employee::getFullName)
                .distinct()
                .toList());

        UUID companyId = cycle.getCompany().getId();
        if (previous != null) {
            Set<PersonDay> days = new HashSet<>(publicationPort.publishedDays(
                    companyId, publicationPort.otherLiveCycles(cycle), employees.keySet(), today));
            days.retainAll(publicationPort.daysOf(previous));
            PublicationChecks.refuse(REFUSED + "Ha pessoas em outro ciclo publicado no mesmo dia", days.stream()
                    .sorted(Comparator.comparing(PersonDay::date))
                    .map(day -> PublicationChecks.describe(employees.get(day.employeeId()), day.date()))
                    .toList());
        }

        // Sem mudanca nos dias vizinhos, a escala volta exatamente ao que era e nao precisa ser revalidada.
        boolean neighborsChanged = changes.stream().anyMatch(change -> change.kind() == LaterChange.Kind.SHIFT
                && !YearMonth.from(change.date()).equals(month));
        if (!neighborsChanged || restored.isEmpty()) {
            return;
        }
        LocalDate first = restored.stream().map(CurrentShift::date).min(LocalDate::compareTo).orElseThrow();
        LocalDate last = restored.stream().map(CurrentShift::date).max(LocalDate::compareTo).orElseThrow();
        List<JornadaPlanejada> unchanged = publicationPort.activeShifts(
                        companyId, employees.keySet(),
                        first.minusDays(PublicationChecks.LABOR_RULE_WINDOW_DAYS),
                        last.plusDays(PublicationChecks.LABOR_RULE_WINDOW_DAYS)).stream()
                .filter(shift -> !plan.shiftsToCancel().contains(shift.id())
                        && !plan.shiftsToCancelAgain().contains(shift.id()))
                .map(PublicationChecks::toJornada)
                .toList();
        PublicationChecks.requireLaborRules(
                unchanged, restored.stream().map(PublicationChecks::toJornada).toList(), employees);
    }

    private static UnchangedDay unchangedDay(Map<UUID, Employee> employees, PersonDay day) {
        Employee employee = employees.get(day.employeeId());
        return new UnchangedDay(employee.getPublicId(), employee.getFullName(), day.date());
    }
}
