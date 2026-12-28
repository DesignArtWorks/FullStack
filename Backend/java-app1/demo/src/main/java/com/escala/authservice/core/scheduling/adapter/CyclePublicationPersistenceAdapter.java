package com.escala.authservice.core.scheduling.adapter;

import com.escala.authservice.core.scheduling.domain.publication.CurrentShift;
import com.escala.authservice.core.scheduling.domain.publication.CurrentSwap;
import com.escala.authservice.core.scheduling.domain.publication.LaterChange;
import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.core.scheduling.domain.publication.PublicationPlan;
import com.escala.authservice.core.scheduling.domain.publication.UndoPlan;
import com.escala.authservice.core.scheduling.port.out.CyclePublicationPort;
import com.escala.authservice.entity.CyclePublicationStatus;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.ScheduleCycle;
import com.escala.authservice.entity.ScheduleCycleAssignment;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.ScheduleCyclePublicationItem;
import com.escala.authservice.entity.ScheduleCycleStatus;
import com.escala.authservice.entity.ShiftStatus;
import com.escala.authservice.entity.ShiftSwapRequest;
import com.escala.authservice.entity.SwapStatus;
import com.escala.authservice.entity.User;
import com.escala.authservice.entity.WorkShift;
import com.escala.authservice.repository.AbsenceRepository;
import com.escala.authservice.repository.ScheduleCycleAssignmentRepository;
import com.escala.authservice.repository.ScheduleCyclePublicationItemRepository;
import com.escala.authservice.repository.ScheduleCyclePublicationRepository;
import com.escala.authservice.repository.ScheduleCycleRepository;
import com.escala.authservice.repository.ShiftSwapRequestRepository;
import com.escala.authservice.repository.TimeRecordRepository;
import com.escala.authservice.repository.WorkShiftRepository;
import com.escala.authservice.scheduling.domain.enums.PadraoEscala;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class CyclePublicationPersistenceAdapter implements CyclePublicationPort {
    private static final String SWAP_CANCELLATION_REASON = "Desfeita pela publicacao do ciclo mensal";
    private static final List<ScheduleCycleStatus> LIVE_CYCLES =
            List.of(ScheduleCycleStatus.PUBLICADO, ScheduleCycleStatus.RETIFICADO);
    private static final List<SwapStatus> REVERSIBLE_SWAPS = List.of(
            SwapStatus.PENDING, SwapStatus.COLLEAGUE_APPROVED, SwapStatus.APPROVED, SwapStatus.EFFECTIVE);

    private final ScheduleCycleRepository cycleRepository;
    private final ScheduleCycleAssignmentRepository assignmentRepository;
    private final ScheduleCyclePublicationRepository publicationRepository;
    private final ScheduleCyclePublicationItemRepository itemRepository;
    private final WorkShiftRepository workShiftRepository;
    private final ShiftSwapRequestRepository swapRepository;
    private final AbsenceRepository absenceRepository;
    private final TimeRecordRepository timeRecordRepository;

    @Override
    public Optional<ScheduleCyclePublication> findCurrent(ScheduleCycle cycle) {
        return publicationRepository.findByCompanyIdAndCycleIdAndStatus(
                cycle.getCompany().getId(), cycle.getId(), CyclePublicationStatus.CURRENT);
    }

    @Override
    public Set<UUID> employeesOf(ScheduleCyclePublication publication) {
        return itemRepository.findEmployeeIds(publication.getCompany().getId(), publication.getId());
    }

    @Override
    public Set<UUID> otherLiveCycles(ScheduleCycle cycle) {
        return cycleRepository.findByCompanyIdAndYearAndMonthAndStatusIn(
                        cycle.getCompany().getId(), cycle.getYear(), cycle.getMonth(), LIVE_CYCLES).stream()
                .map(ScheduleCycle::getId)
                .filter(id -> !Objects.equals(id, cycle.getId()))
                .collect(Collectors.toSet());
    }

    @Override
    public Set<PersonDay> publishedDays(
            UUID companyId, Set<UUID> cycleIds, Collection<UUID> employeeIds, LocalDate from) {
        if (cycleIds.isEmpty() || employeeIds.isEmpty()) {
            return Set.of();
        }
        Set<PersonDay> days = new HashSet<>(itemRepository.findDays(
                companyId, cycleIds, employeeIds, from, CyclePublicationStatus.CURRENT));
        Set<UUID> withoutCopy = new HashSet<>(cycleIds);
        withoutCopy.removeAll(publicationRepository.findCycleIds(companyId, cycleIds, CyclePublicationStatus.CURRENT));
        if (!withoutCopy.isEmpty()) {
            assignmentRepository.findByCycleIdInAndEmployeeIdInAndAssignmentDateGreaterThanEqual(
                            withoutCopy, employeeIds, from)
                    .forEach(assignment -> days.add(
                            new PersonDay(assignment.getEmployee().getId(), assignment.getAssignmentDate())));
        }
        return days;
    }

    @Override
    public List<CurrentShift> activeShifts(UUID companyId, Collection<UUID> employeeIds, LocalDate from, LocalDate to) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        return workShiftRepository.findActiveForPublication(companyId, employeeIds, from, to).stream()
                .map(CyclePublicationPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public List<CurrentSwap> reversibleSwaps(UUID companyId, Collection<UUID> employeeIds, LocalDate from) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        return swapRepository.findReversible(companyId, employeeIds, REVERSIBLE_SWAPS, from)
                .stream()
                .map(swap -> toDomain(swap, swap.getStatus()))
                .toList();
    }

    @Override
    public ScheduleCyclePublication apply(
            ScheduleCycle cycle,
            User publishedBy,
            LocalDate effectiveFrom,
            List<ScheduleCycleAssignment> assignments,
            PublicationPlan plan
    ) {
        findCurrent(cycle).ifPresent(previous -> {
            previous.setStatus(CyclePublicationStatus.SUPERSEDED);
            publicationRepository.saveAndFlush(previous);
        });
        ScheduleCyclePublication publication = publicationRepository.saveAndFlush(ScheduleCyclePublication.builder()
                .company(cycle.getCompany())
                .cycle(cycle)
                .businessVersion(cycle.getBusinessVersion())
                .status(CyclePublicationStatus.CURRENT)
                .effectiveFrom(effectiveFrom)
                .publishedAt(OffsetDateTime.now())
                .publishedBy(publishedBy)
                .createdShifts(plan.shiftsToCreate().size())
                .cancelledShifts(plan.shiftsToCancel().size())
                .cancelledSwaps(plan.swapsToCancel().size())
                .keptSwaps(plan.swapsKept().size())
                .build());
        itemRepository.saveAll(assignments.stream().map(assignment -> toItem(cycle, publication, assignment)).toList());

        cancelSwaps(plan.swapsToCancel(), publication);
        cancelShifts(plan.shiftsToCancel(), publication);
        // O indice unico de turno ativo por pessoa e dia exige gravar os cancelamentos antes dos novos turnos.
        workShiftRepository.flush();
        restoreShifts(plan.shiftsToRestore());
        createShifts(cycle, publication, assignments, plan);
        workShiftRepository.flush();
        publication.setAppliedAt(publicationRepository.databaseNow().atOffset(ZoneOffset.UTC));
        return publication;
    }

    @Override
    public Set<UUID> editedShifts(UUID companyId, Collection<UUID> shiftIds) {
        List<WorkShift> shifts = workShiftRepository.findAllById(shiftIds);
        Set<UUID> publications = shifts.stream()
                .map(WorkShift::getCyclePublication)
                .filter(Objects::nonNull)
                .map(ScheduleCyclePublication::getId)
                .collect(Collectors.toSet());
        Map<String, ScheduleCyclePublicationItem> items = publications.isEmpty() ? Map.of()
                : itemRepository.findByCompanyIdAndPublicationIdIn(companyId, publications).stream()
                        .collect(Collectors.toMap(
                                item -> itemKey(item.getPublication(), item.getEmployee(), item.getAssignmentDate()),
                                Function.identity()));
        return shifts.stream()
                .filter(shift -> shift.getCyclePublication() == null || !samePlan(shift, items.get(
                        itemKey(shift.getCyclePublication(), shift.getEmployee(), shift.getShiftDate()))))
                .map(WorkShift::getId)
                .collect(Collectors.toSet());
    }

    private static String itemKey(ScheduleCyclePublication publication, Employee employee, LocalDate date) {
        return publication.getId() + "|" + employee.getId() + "|" + date;
    }

    private static boolean samePlan(WorkShift shift, ScheduleCyclePublicationItem item) {
        return item != null
                && shift.getStartTime().equals(item.getStartTime())
                && shift.getEndTime().equals(item.getEndTime())
                && shift.getWorkMode().name().equals(item.getModality().name())
                && shift.getPadraoEscala() == PadraoEscala.COMUM
                && (shift.getNotes() == null || shift.getNotes().isBlank());
    }

    @Override
    public Set<PersonDay> manuallyRemovedDays(ScheduleCyclePublication publication, LocalDate from) {
        List<WorkShift> removed = workShiftRepository
                .findCreatedByPublication(publication.getCompany().getId(), publication.getId()).stream()
                .filter(shift -> shift.getStatus() == ShiftStatus.CANCELLED && shift.getCancelledByPublication() == null)
                .filter(shift -> !shift.getShiftDate().isBefore(from))
                .toList();
        if (removed.isEmpty()) {
            return Set.of();
        }
        Set<UUID> swapped = swapRepository.findOriginalShiftIds(
                removed.stream().map(WorkShift::getId).toList(), List.of(SwapStatus.APPROVED, SwapStatus.EFFECTIVE));
        return removed.stream()
                .filter(shift -> !swapped.contains(shift.getId()))
                .map(shift -> new PersonDay(shift.getEmployee().getId(), shift.getShiftDate()))
                .collect(Collectors.toSet());
    }

    @Override
    public Optional<ScheduleCyclePublication> findPrevious(ScheduleCycle cycle) {
        return publicationRepository.findFirstByCompanyIdAndCycleIdAndStatusOrderByBusinessVersionDesc(
                cycle.getCompany().getId(), cycle.getId(), CyclePublicationStatus.SUPERSEDED);
    }

    @Override
    public Set<PersonDay> daysOf(ScheduleCyclePublication publication) {
        return itemRepository.findByCompanyIdAndPublicationIdIn(
                        publication.getCompany().getId(), List.of(publication.getId())).stream()
                .map(item -> new PersonDay(item.getEmployee().getId(), item.getAssignmentDate()))
                .collect(Collectors.toSet());
    }

    @Override
    public Set<PersonDay> workDaysOf(ScheduleCyclePublication publication) {
        return itemRepository.findByCompanyIdAndPublicationIdIn(
                        publication.getCompany().getId(), List.of(publication.getId())).stream()
                .filter(item -> "WORKED".equals(item.getLegendImpact()))
                .map(item -> new PersonDay(item.getEmployee().getId(), item.getAssignmentDate()))
                .collect(Collectors.toSet());
    }

    @Override
    public List<CurrentShift> shiftsCreatedBy(ScheduleCyclePublication publication) {
        return workShiftRepository.findCreatedByPublication(publication.getCompany().getId(), publication.getId())
                .stream().map(CyclePublicationPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<CurrentShift> shiftsCancelledBy(ScheduleCyclePublication publication) {
        return workShiftRepository.findCancelledByPublication(publication.getCompany().getId(), publication.getId())
                .stream().map(CyclePublicationPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<CurrentSwap> swapsCancelledBy(ScheduleCyclePublication publication) {
        return swapRepository.findCancelledByPublication(publication.getCompany().getId(), publication.getId())
                .stream().map(swap -> toDomain(swap, swap.getStatusBeforeCancellation())).toList();
    }

    @Override
    public List<LaterChange> changesSince(
            ScheduleCyclePublication publication, Collection<UUID> employeeIds, LocalDate from, OffsetDateTime dayStart) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        UUID companyId = publication.getCompany().getId();
        OffsetDateTime since = publication.getAppliedAt();
        List<LaterChange> changes = new ArrayList<>();
        workShiftRepository.findDaysChangedSince(companyId, employeeIds, from, since)
                .forEach(day -> changes.add(new LaterChange(day.employeeId(), day.date(), LaterChange.Kind.SHIFT)));
        absenceRepository.findDaysChangedSince(companyId, employeeIds, from, since)
                .forEach(day -> changes.add(new LaterChange(day.employeeId(), day.date(), LaterChange.Kind.ABSENCE)));
        swapRepository.findChangedSince(companyId, employeeIds, from, since).forEach(swap ->
                Stream.of(swap.getOriginalShift().getShiftDate(), swap.getCompensationDate())
                        .filter(date -> date != null && !date.isBefore(from))
                        .forEach(date -> changes.add(
                                new LaterChange(swap.getRequester().getId(), date, LaterChange.Kind.SWAP))));
        timeRecordRepository.findEmployeesWithRecordsSince(
                        companyId, employeeIds, since.isAfter(dayStart) ? since : dayStart)
                .forEach(employeeId -> changes.add(new LaterChange(employeeId, from, LaterChange.Kind.ATTENDANCE)));
        return changes;
    }

    @Override
    public void undo(ScheduleCyclePublication publication, ScheduleCyclePublication previous, UndoPlan plan) {
        cancelShifts(plan.shiftsToCancel(), publication);
        List<WorkShift> returned = workShiftRepository.findAllById(plan.shiftsToCancelAgain());
        returned.forEach(shift -> shift.setStatus(ShiftStatus.CANCELLED));
        workShiftRepository.saveAll(returned);
        workShiftRepository.flush();

        List<WorkShift> restored = workShiftRepository.findAllById(plan.shiftsToRestore());
        restored.forEach(shift -> {
            shift.setStatus(shift.getStatusBeforeCancellation());
            shift.setStatusBeforeCancellation(null);
            shift.setCancelledByPublication(null);
        });
        workShiftRepository.saveAll(restored);
        List<ShiftSwapRequest> swaps = swapRepository.findAllById(plan.swapsToRestore());
        swaps.forEach(swap -> {
            swap.setStatus(swap.getStatusBeforeCancellation());
            swap.setStatusBeforeCancellation(null);
            swap.setCancelledByPublication(null);
            swap.setCancellationReason(null);
        });
        swapRepository.saveAll(swaps);

        // O indice unico de versao vigente exige gravar a desfeita antes de reativar a anterior.
        publication.setStatus(CyclePublicationStatus.UNDONE);
        publicationRepository.saveAndFlush(publication);
        if (previous != null) {
            previous.setStatus(CyclePublicationStatus.CURRENT);
            publicationRepository.saveAndFlush(previous);
        }
    }

    @Override
    public int nextVersion(ScheduleCycle cycle) {
        Integer last = publicationRepository.findLastVersion(cycle.getCompany().getId(), cycle.getId());
        return Math.max(cycle.getBusinessVersion(), last == null ? 0 : last) + 1;
    }

    private void cancelSwaps(Set<UUID> swapIds, ScheduleCyclePublication publication) {
        List<ShiftSwapRequest> swaps = swapRepository.findAllById(swapIds);
        swaps.forEach(swap -> {
            swap.setStatusBeforeCancellation(swap.getStatus());
            swap.setStatus(SwapStatus.CANCELLED);
            swap.setCancelledByPublication(publication);
            swap.setCancellationReason(SWAP_CANCELLATION_REASON);
        });
        swapRepository.saveAll(swaps);
    }

    private void cancelShifts(Set<UUID> shiftIds, ScheduleCyclePublication publication) {
        List<WorkShift> shifts = workShiftRepository.findAllById(shiftIds);
        shifts.forEach(shift -> {
            shift.setStatusBeforeCancellation(shift.getStatus());
            shift.setStatus(ShiftStatus.CANCELLED);
            shift.setCancelledByPublication(publication);
        });
        workShiftRepository.saveAll(shifts);
    }

    private void restoreShifts(Set<UUID> shiftIds) {
        List<WorkShift> shifts = workShiftRepository.findAllById(shiftIds);
        shifts.forEach(shift -> shift.setStatus(ShiftStatus.SCHEDULED));
        workShiftRepository.saveAll(shifts);
    }

    private void createShifts(
            ScheduleCycle cycle,
            ScheduleCyclePublication publication,
            List<ScheduleCycleAssignment> assignments,
            PublicationPlan plan
    ) {
        Map<UUID, Employee> employees = new HashMap<>();
        assignments.forEach(assignment -> employees.put(assignment.getEmployee().getId(), assignment.getEmployee()));
        workShiftRepository.saveAll(plan.shiftsToCreate().stream()
                .map(day -> WorkShift.builder()
                        .employee(employees.get(day.employeeId()))
                        .shiftDate(day.date())
                        .startTime(day.startTime())
                        .endTime(day.endTime())
                        .status(ShiftStatus.SCHEDULED)
                        .workMode(day.workMode())
                        .scheduleCycle(cycle)
                        .cyclePublication(publication)
                        .build())
                .toList());
    }

    private static ScheduleCyclePublicationItem toItem(
            ScheduleCycle cycle, ScheduleCyclePublication publication, ScheduleCycleAssignment assignment) {
        boolean worked = "WORKED".equals(assignment.getLegendImpact());
        LocalTime start = assignment.getStartTime() != null ? assignment.getStartTime() : cycle.getDefaultStartTime();
        LocalTime end = assignment.getEndTime() != null ? assignment.getEndTime() : cycle.getDefaultEndTime();
        return ScheduleCyclePublicationItem.builder()
                .company(cycle.getCompany())
                .publication(publication)
                .employee(assignment.getEmployee())
                .assignmentDate(assignment.getAssignmentDate())
                .legendCode(assignment.getLegendCode())
                .legendLabel(assignment.getLegendLabel())
                .legendImpact(assignment.getLegendImpact())
                .plannedMinutes(assignment.getPlannedMinutes())
                .modality(assignment.getModality())
                .startTime(worked ? start : null)
                .endTime(worked ? end : null)
                .build();
    }

    private CurrentSwap toDomain(ShiftSwapRequest swap, SwapStatus status) {
        WorkShift original = swap.getOriginalShift();
        return new CurrentSwap(
                swap.getId(),
                status,
                toDomain(original),
                swap.getCompensationShift() == null ? null : toDomain(swap.getCompensationShift()),
                !workShiftRepository.existsByEmployeeIdAndShiftDateAndStatusNot(
                        original.getEmployee().getId(), original.getShiftDate(), ShiftStatus.CANCELLED)
        );
    }

    private static CurrentShift toDomain(WorkShift shift) {
        return new CurrentShift(
                shift.getId(),
                shift.getEmployee().getId(),
                shift.getShiftDate(),
                shift.getStartTime(),
                shift.getEndTime(),
                shift.getStatus(),
                shift.getPadraoEscala(),
                shift.getScheduleCycle() == null ? null : shift.getScheduleCycle().getId(),
                shift.getVersion() == null ? 0 : shift.getVersion()
        );
    }
}
