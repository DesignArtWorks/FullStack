package com.escala.authservice.core.scheduling.adapter;

import com.escala.authservice.core.scheduling.domain.publication.CurrentShift;
import com.escala.authservice.core.scheduling.domain.publication.CurrentSwap;
import com.escala.authservice.core.scheduling.domain.publication.PersonDay;
import com.escala.authservice.core.scheduling.domain.publication.PublicationPlan;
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
import com.escala.authservice.repository.ScheduleCycleAssignmentRepository;
import com.escala.authservice.repository.ScheduleCyclePublicationItemRepository;
import com.escala.authservice.repository.ScheduleCyclePublicationRepository;
import com.escala.authservice.repository.ScheduleCycleRepository;
import com.escala.authservice.repository.ShiftSwapRequestRepository;
import com.escala.authservice.repository.WorkShiftRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
                .map(this::toDomain)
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
        return publication;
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

    private CurrentSwap toDomain(ShiftSwapRequest swap) {
        WorkShift original = swap.getOriginalShift();
        return new CurrentSwap(
                swap.getId(),
                swap.getStatus(),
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
                shift.getScheduleCycle() == null ? null : shift.getScheduleCycle().getId()
        );
    }
}
