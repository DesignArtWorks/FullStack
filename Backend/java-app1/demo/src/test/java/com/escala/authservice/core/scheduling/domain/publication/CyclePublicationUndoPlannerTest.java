package com.escala.authservice.core.scheduling.domain.publication;

import com.escala.authservice.entity.ShiftStatus;
import com.escala.authservice.entity.SwapStatus;
import com.escala.authservice.scheduling.domain.enums.PadraoEscala;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("184-ciclo-escala-diaria: calculo para desfazer uma publicacao")
class CyclePublicationUndoPlannerTest {
    private static final YearMonth MONTH = YearMonth.of(2027, 3);
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 3, 10, 9, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    private final CyclePublicationUndoPlanner planner = new CyclePublicationUndoPlanner();
    private final UUID ana = UUID.randomUUID();

    @Test
    @DisplayName("hoje so muda se nenhum turno envolvido ja comecou")
    void closesTodayWhenAnyShiftStarted() {
        CurrentShift later = shift(TODAY, 14, ShiftStatus.SCHEDULED);
        CurrentShift earlier = shift(TODAY, 8, ShiftStatus.CANCELLED);
        CurrentShift tomorrow = shift(TODAY.plusDays(1), 8, ShiftStatus.SCHEDULED);

        UndoPlan plan = plan(List.of(later, tomorrow), List.of(earlier), List.of(), List.of());

        assertThat(plan.shiftsToCancel()).containsExactly(tomorrow.id());
        assertThat(plan.shiftsToRestore()).isEmpty();
        assertThat(plan.keptDays()).containsExactly(new PersonDay(ana, TODAY));
        assertThat(plan.laterChanges()).isEmpty();
    }

    @Test
    @DisplayName("mudancas em dias passados, ja iniciados ou fora do alcance nao impedem")
    void ignoresChangesOutsideReach() {
        CurrentShift started = shift(TODAY, 8, ShiftStatus.SCHEDULED);
        LaterChange yesterday = change(TODAY.minusDays(1));
        LaterChange today = change(TODAY);
        LaterChange nextMonth = change(MONTH.plusMonths(1).atDay(3));
        LaterChange emptyDay = change(TODAY.plusDays(5));

        UndoPlan plan = plan(List.of(started), List.of(), List.of(), List.of(yesterday, today, nextMonth, emptyDay));

        assertThat(plan.laterChanges()).containsExactly(emptyDay);
    }

    @Test
    @DisplayName("dias de uma troca a devolver contam mesmo em outro mes")
    void reachesSwapDaysInOtherMonths() {
        CurrentShift original = shift(MONTH.plusMonths(1).atDay(3), 8, ShiftStatus.SCHEDULED);
        CurrentShift compensation = shift(TODAY.plusDays(1), 8, ShiftStatus.CANCELLED);
        CurrentSwap swap = new CurrentSwap(UUID.randomUUID(), SwapStatus.APPROVED, original, compensation, false);
        LaterChange change = change(original.date());

        UndoPlan plan = plan(List.of(), List.of(compensation), List.of(swap), List.of(change));

        assertThat(plan.shiftsToCancelAgain()).containsExactly(original.id());
        assertThat(plan.shiftsToRestore()).containsExactly(compensation.id());
        assertThat(plan.swapsToRestore()).containsExactly(swap.id());
        assertThat(plan.laterChanges()).containsExactly(change);
    }

    @Test
    @DisplayName("turno levado para um dia que a versao nao tinha e mudanca posterior")
    void detectsMovedShift() {
        CurrentShift moved = shift(TODAY.plusDays(40), 8, ShiftStatus.SCHEDULED);

        UndoPlan plan = planner.plan(MONTH, NOW, Set.of(new PersonDay(ana, TODAY.plusDays(2))),
                List.of(moved), List.of(), List.of(), List.of());

        assertThat(plan.shiftsToCancel()).isEmpty();
        assertThat(plan.laterChanges()).containsExactly(change(moved.date()));
    }

    private UndoPlan plan(List<CurrentShift> created, List<CurrentShift> cancelled,
                          List<CurrentSwap> swaps, List<LaterChange> changes) {
        Set<PersonDay> workDays = created.stream()
                .map(shift -> new PersonDay(shift.employeeId(), shift.date())).collect(Collectors.toSet());
        return planner.plan(MONTH, NOW, workDays, created, cancelled, swaps, changes);
    }

    private LaterChange change(LocalDate date) {
        return new LaterChange(ana, date, LaterChange.Kind.SHIFT);
    }

    private CurrentShift shift(LocalDate date, int startHour, ShiftStatus status) {
        return new CurrentShift(UUID.randomUUID(), ana, date, LocalTime.of(startHour, 0), LocalTime.of(18, 0),
                status, PadraoEscala.COMUM, null, 0);
    }
}
