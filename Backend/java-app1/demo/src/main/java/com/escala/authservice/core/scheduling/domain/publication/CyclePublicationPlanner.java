package com.escala.authservice.core.scheduling.domain.publication;

import com.escala.authservice.entity.ShiftStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Calcula a substituicao da escala diaria por um ciclo mensal (184-ciclo-escala-diaria).
 * Alcanca so as pessoas do ciclo ou da versao anterior dele, de hoje ate o fim do mes. Dias passados,
 * turnos ja iniciados e turnos de outro ciclo publicado nao mudam.
 */
public class CyclePublicationPlanner {

    /**
     * @param now             data e hora atuais no fuso do ciclo
     * @param employees       pessoas do ciclo e da versao anterior
     * @param shifts          turnos dessas pessoas no mes
     * @param otherLiveCycles ciclos publicados do mesmo mes, exceto este
     */
    public PublicationPlan plan(
            YearMonth month,
            LocalDateTime now,
            Set<UUID> employees,
            List<PlannedDay> days,
            List<CurrentShift> shifts,
            List<CurrentSwap> swaps,
            Set<UUID> otherLiveCycles
    ) {
        Set<UUID> toCancel = new LinkedHashSet<>();
        Set<String> keptDays = new HashSet<>();
        Set<String> otherCycleDays = new HashSet<>();
        for (CurrentShift shift : shifts) {
            if (!shift.active() || !employees.contains(shift.employeeId()) || !inWindow(shift.date(), month, now)) {
                continue;
            }
            if (belongsTo(otherLiveCycles, shift)) {
                otherCycleDays.add(key(shift.employeeId(), shift.date()));
            } else if (shift.status() != ShiftStatus.SCHEDULED || started(shift, now)) {
                keptDays.add(key(shift.employeeId(), shift.date()));
            } else {
                toCancel.add(shift.id());
            }
        }

        Set<UUID> toRestore = new LinkedHashSet<>();
        Set<UUID> swapsToCancel = new LinkedHashSet<>();
        Set<UUID> swapsKept = new LinkedHashSet<>();
        for (CurrentSwap swap : swaps) {
            CurrentShift original = swap.original();
            CurrentShift compensation = swap.compensation();
            boolean originalReached = swap.applied()
                    ? employees.contains(original.employeeId()) && inWindow(original.date(), month, now)
                            && !belongsTo(otherLiveCycles, original)
                    : toCancel.contains(original.id());
            boolean compensationReached = compensation != null && toCancel.contains(compensation.id());
            if (!originalReached && !compensationReached) {
                continue;
            }
            if (swap.applied() && (started(original, now) || (compensation != null && started(compensation, now)))) {
                swapsKept.add(swap.id());
                if (original.date().equals(now.toLocalDate()) && started(original, now)) {
                    // A folga obtida na troca ja comecou hoje.
                    keptDays.add(key(original.employeeId(), original.date()));
                }
                continue;
            }
            swapsToCancel.add(swap.id());
            if (!swap.applied()) {
                continue;
            }
            // Desfazer a troca vale para os dois dias, mesmo quando um deles esta em outro mes.
            if (compensation != null && compensation.status() == ShiftStatus.SCHEDULED) {
                toCancel.add(compensation.id());
            }
            if (!originalReached && original.status() == ShiftStatus.CANCELLED && swap.originalDayFree()) {
                toRestore.add(original.id());
            }
        }

        List<PlannedDay> toCreate = new ArrayList<>();
        List<PlannedDay> conflicts = new ArrayList<>();
        for (PlannedDay day : days) {
            if (!day.generatesShift() || !inWindow(day.date(), month, now)) {
                continue;
            }
            String key = key(day.employeeId(), day.date());
            if (otherCycleDays.contains(key)) {
                conflicts.add(day);
            } else if (!keptDays.contains(key)) {
                toCreate.add(day);
            }
        }
        return new PublicationPlan(toCreate, toCancel, toRestore, swapsToCancel, swapsKept, conflicts);
    }

    private static boolean inWindow(LocalDate date, YearMonth month, LocalDateTime now) {
        return YearMonth.from(date).equals(month) && !date.isBefore(now.toLocalDate());
    }

    private static boolean started(CurrentShift shift, LocalDateTime now) {
        return !LocalDateTime.of(shift.date(), shift.startTime()).isAfter(now);
    }

    private static boolean belongsTo(Set<UUID> cycles, CurrentShift shift) {
        return shift.cycleId() != null && cycles.contains(shift.cycleId());
    }

    private static String key(UUID employeeId, LocalDate date) {
        return employeeId + "|" + date;
    }
}
