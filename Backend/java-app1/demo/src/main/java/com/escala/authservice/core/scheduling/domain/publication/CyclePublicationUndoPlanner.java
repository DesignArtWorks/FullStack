package com.escala.authservice.core.scheduling.domain.publication;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Calcula como desfazer a publicacao vigente de um ciclo (184-ciclo-escala-diaria, Recuperacao).
 * Vale so de hoje em diante. Um dia em que algum turno envolvido ja comecou conta como passado.
 */
public class CyclePublicationUndoPlanner {
    private static final Comparator<PersonDay> BY_DATE =
            Comparator.comparing(PersonDay::date).thenComparing(PersonDay::employeeId);

    /**
     * @param now               data e hora atuais no fuso do ciclo
     * @param publishedWorkDays dias de trabalho da copia publicada
     * @param created           turnos criados pela publicacao, em qualquer status
     * @param cancelled         turnos cancelados por ela
     * @param swaps             trocas desfeitas por ela, com o status anterior
     * @param changes           mudancas posteriores das pessoas alcancadas, de hoje em diante
     */
    public UndoPlan plan(
            YearMonth month,
            LocalDateTime now,
            Set<PersonDay> publishedWorkDays,
            List<CurrentShift> created,
            List<CurrentShift> cancelled,
            List<CurrentSwap> swaps,
            Collection<LaterChange> changes
    ) {
        LocalDate today = now.toLocalDate();
        Set<PersonDay> closedDays = new HashSet<>();
        Stream.concat(created.stream(), cancelled.stream())
                .filter(shift -> started(shift, now))
                .forEach(shift -> closedDays.add(day(shift)));

        Set<UUID> toCancel = new LinkedHashSet<>();
        List<LaterChange> laterChanges = new ArrayList<>();
        for (CurrentShift shift : created) {
            if (!publishedWorkDays.contains(day(shift))) {
                // O turno foi levado para outro dia ou outra pessoa.
                laterChanges.add(new LaterChange(shift.employeeId(), shift.date(), LaterChange.Kind.SHIFT));
            } else if (shift.active() && !closedDays.contains(day(shift))) {
                toCancel.add(shift.id());
            }
        }

        Set<UUID> toRestore = new LinkedHashSet<>();
        cancelled.stream()
                .filter(shift -> !closedDays.contains(day(shift)))
                .forEach(shift -> toRestore.add(shift.id()));

        Set<UUID> swapsToRestore = new LinkedHashSet<>();
        Set<UUID> toCancelAgain = new LinkedHashSet<>();
        Set<PersonDay> swapDays = new HashSet<>();
        Set<PersonDay> startedSwapDays = new HashSet<>();
        for (CurrentSwap swap : swaps) {
            swapsToRestore.add(swap.id());
            if (swap.applied() && swap.original().active()) {
                toCancelAgain.add(swap.original().id());
            }
            Stream.of(swap.original(), swap.compensation())
                    .filter(Objects::nonNull)
                    .forEach(shift -> {
                        swapDays.add(day(shift));
                        if (started(shift, now) || closedDays.contains(day(shift))) {
                            startedSwapDays.add(day(shift));
                        }
                    });
        }

        changes.stream()
                .filter(change -> !change.date().isBefore(today))
                .filter(change -> !closedDays.contains(change.day()))
                .filter(change -> YearMonth.from(change.date()).equals(month) || swapDays.contains(change.day()))
                .forEach(laterChanges::add);

        return new UndoPlan(
                toCancel,
                toCancelAgain,
                toRestore,
                swapsToRestore,
                closedDays.stream().sorted(BY_DATE).toList(),
                laterChanges.stream().distinct()
                        .sorted(Comparator.comparing(LaterChange::day, BY_DATE).thenComparing(LaterChange::kind))
                        .toList(),
                startedSwapDays.stream().sorted(BY_DATE).toList());
    }

    private static PersonDay day(CurrentShift shift) {
        return new PersonDay(shift.employeeId(), shift.date());
    }

    private static boolean started(CurrentShift shift, LocalDateTime now) {
        return !LocalDateTime.of(shift.date(), shift.startTime()).isAfter(now);
    }
}
