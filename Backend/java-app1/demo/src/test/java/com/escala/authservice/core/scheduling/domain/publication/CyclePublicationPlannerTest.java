package com.escala.authservice.core.scheduling.domain.publication;

import com.escala.authservice.entity.ShiftStatus;
import com.escala.authservice.entity.SwapStatus;
import com.escala.authservice.entity.WorkMode;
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

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("184-ciclo-escala-diaria: calculo da substituicao da escala diaria")
class CyclePublicationPlannerTest {
    private static final YearMonth MONTH = YearMonth.of(2027, 3);
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 3, 10, 9, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();

    private final CyclePublicationPlanner planner = new CyclePublicationPlanner();
    private final UUID ana = UUID.randomUUID();
    private final UUID bia = UUID.randomUUID();
    private final UUID otherCycle = UUID.randomUUID();

    @Test
    @DisplayName("FR-008: so dias de trabalho geram turno")
    void createsOnlyWorkedDays() {
        PlannedDay work = work(ana, TODAY.plusDays(1));
        PlannedDay rest = new PlannedDay(ana, TODAY.plusDays(2), false, null, null, WorkMode.PRESENCIAL);

        PublicationPlan plan = plan(Set.of(ana), List.of(work, rest), List.of(), List.of());

        assertThat(plan.shiftsToCreate()).containsExactly(work);
        assertThat(plan.shiftsToCancel()).isEmpty();
    }

    @Test
    @DisplayName("FR-002: dias passados nao sao criados nem cancelados")
    void leavesPastDaysUntouched() {
        CurrentShift past = shift(ana, TODAY.minusDays(1), 8);
        CurrentShift future = shift(ana, TODAY.plusDays(1), 8);

        PublicationPlan plan = plan(Set.of(ana), List.of(work(ana, TODAY.minusDays(1))), List.of(past, future), List.of());

        assertThat(plan.shiftsToCreate()).isEmpty();
        assertThat(plan.shiftsToCancel()).containsExactly(future.id());
    }

    @Test
    @DisplayName("turno de hoje ja iniciado fica; o que ainda nao comecou e substituido")
    void keepsShiftAlreadyStartedToday() {
        CurrentShift started = shift(ana, TODAY, 9);
        CurrentShift later = shift(bia, TODAY, 10);

        PublicationPlan plan = plan(Set.of(ana, bia), List.of(work(ana, TODAY), work(bia, TODAY)),
                List.of(started, later), List.of());

        assertThat(plan.shiftsToCancel()).containsExactly(later.id());
        assertThat(plan.shiftsToCreate()).extracting(PlannedDay::employeeId).containsExactly(bia);
    }

    @Test
    @DisplayName("turno com presenca ou falta registrada nao e substituido")
    void keepsShiftWithAttendance() {
        CurrentShift worked = new CurrentShift(UUID.randomUUID(), ana, TODAY.plusDays(1), LocalTime.of(8, 0),
                LocalTime.of(17, 0), ShiftStatus.ABSENT, PadraoEscala.COMUM, null, 0);

        PublicationPlan plan = plan(Set.of(ana), List.of(work(ana, TODAY.plusDays(1))), List.of(worked), List.of());

        assertThat(plan.shiftsToCancel()).isEmpty();
        assertThat(plan.shiftsToCreate()).isEmpty();
    }

    @Test
    @DisplayName("RN-PLAN-184-04: quem saiu do ciclo perde os turnos e quem nunca esteve nele nao muda")
    void reachesOnlyCyclePeople() {
        CurrentShift removedPerson = shift(ana, TODAY.plusDays(3), 8);
        CurrentShift outsider = shift(bia, TODAY.plusDays(3), 8);

        PublicationPlan plan = plan(Set.of(ana), List.of(), List.of(removedPerson, outsider), List.of());

        assertThat(plan.shiftsToCancel()).containsExactly(removedPerson.id());
    }

    @Test
    @DisplayName("turno de outro ciclo publicado e preservado e, no mesmo dia, vira conflito")
    void preservesOtherPublishedCycle() {
        CurrentShift sameDay = shift(ana, TODAY.plusDays(1), 8, ShiftStatus.SCHEDULED, otherCycle);
        CurrentShift otherDay = shift(ana, TODAY.plusDays(2), 8, ShiftStatus.SCHEDULED, otherCycle);
        PlannedDay planned = work(ana, TODAY.plusDays(1));

        PublicationPlan plan = plan(Set.of(ana), List.of(planned), List.of(sameDay, otherDay), List.of());

        assertThat(plan.shiftsToCancel()).isEmpty();
        assertThat(plan.shiftsToCreate()).isEmpty();
        assertThat(plan.conflicts()).containsExactly(planned);
    }

    @Test
    @DisplayName("FR-004: troca pendente de turno substituido e cancelada")
    void cancelsPendingSwap() {
        CurrentShift original = shift(ana, TODAY.plusDays(2), 8);
        CurrentSwap swap = new CurrentSwap(UUID.randomUUID(), SwapStatus.PENDING, original, null, false);

        PublicationPlan plan = plan(Set.of(ana), List.of(), List.of(original), List.of(swap));

        assertThat(plan.swapsToCancel()).containsExactly(swap.id());
        assertThat(plan.shiftsToRestore()).isEmpty();
    }

    @Test
    @DisplayName("troca aplicada com os dois dias no mes e desfeita e a compensacao sai")
    void undoesAppliedSwapInsideMonth() {
        CurrentShift original = shift(ana, TODAY.plusDays(2), 8, ShiftStatus.CANCELLED, null);
        CurrentShift compensation = shift(ana, TODAY.plusDays(5), 8);
        CurrentSwap swap = new CurrentSwap(UUID.randomUUID(), SwapStatus.EFFECTIVE, original, compensation, true);

        PublicationPlan plan = plan(Set.of(ana), List.of(work(ana, TODAY.plusDays(2))), List.of(compensation), List.of(swap));

        assertThat(plan.swapsToCancel()).containsExactly(swap.id());
        assertThat(plan.shiftsToCancel()).containsExactly(compensation.id());
        assertThat(plan.shiftsToRestore()).isEmpty();
        assertThat(plan.shiftsToCreate()).hasSize(1);
    }

    @Test
    @DisplayName("ao desfazer troca com o outro dia no mes seguinte, os dois dias voltam ao que eram")
    void undoesAppliedSwapAcrossMonths() {
        LocalDate nextMonth = LocalDate.of(2027, 4, 5);
        CurrentShift originalNextMonth = shift(ana, nextMonth, 8, ShiftStatus.CANCELLED, null);
        CurrentShift compensationHere = shift(ana, TODAY.plusDays(5), 8);
        CurrentSwap restoring = new CurrentSwap(
                UUID.randomUUID(), SwapStatus.EFFECTIVE, originalNextMonth, compensationHere, true);
        CurrentShift originalHere = shift(ana, TODAY.plusDays(2), 8, ShiftStatus.CANCELLED, null);
        CurrentShift compensationNextMonth = shift(ana, nextMonth.plusDays(1), 8);
        CurrentSwap removing = new CurrentSwap(
                UUID.randomUUID(), SwapStatus.APPROVED, originalHere, compensationNextMonth, true);

        PublicationPlan plan = plan(Set.of(ana), List.of(), List.of(compensationHere), List.of(restoring, removing));

        assertThat(plan.swapsToCancel()).containsExactlyInAnyOrder(restoring.id(), removing.id());
        assertThat(plan.shiftsToRestore()).containsExactly(originalNextMonth.id());
        assertThat(plan.shiftsToCancel()).containsExactlyInAnyOrder(compensationHere.id(), compensationNextMonth.id());
    }

    @Test
    @DisplayName("troca com um dos dias ja cumprido nao e cancelada, so informada")
    void keepsSwapWithFulfilledDay() {
        CurrentShift original = shift(ana, TODAY.minusDays(3), 8, ShiftStatus.CANCELLED, null);
        CurrentShift compensation = shift(ana, TODAY.plusDays(5), 8);
        CurrentSwap swap = new CurrentSwap(UUID.randomUUID(), SwapStatus.EFFECTIVE, original, compensation, true);

        PublicationPlan plan = plan(Set.of(ana), List.of(), List.of(compensation), List.of(swap));

        assertThat(plan.swapsToCancel()).isEmpty();
        assertThat(plan.swapsKept()).containsExactly(swap.id());
        assertThat(plan.shiftsToCancel()).containsExactly(compensation.id());
    }

    @Test
    @DisplayName("folga de hoje obtida em troca ja iniciada nao vira turno")
    void keepsDayOffAlreadyStartedToday() {
        CurrentShift original = shift(ana, TODAY, 8, ShiftStatus.CANCELLED, null);
        CurrentShift compensation = shift(ana, TODAY.plusDays(5), 8);
        CurrentSwap swap = new CurrentSwap(UUID.randomUUID(), SwapStatus.EFFECTIVE, original, compensation, true);

        PublicationPlan plan = plan(Set.of(ana), List.of(work(ana, TODAY)), List.of(compensation), List.of(swap));

        assertThat(plan.shiftsToCreate()).isEmpty();
        assertThat(plan.swapsKept()).containsExactly(swap.id());
    }

    private PublicationPlan plan(
            Set<UUID> employees, List<PlannedDay> days, List<CurrentShift> shifts, List<CurrentSwap> swaps) {
        return planner.plan(MONTH, NOW, employees, days, shifts, swaps, Set.of(otherCycle));
    }

    private static PlannedDay work(UUID employee, LocalDate date) {
        return new PlannedDay(employee, date, true, LocalTime.of(8, 0), LocalTime.of(17, 0), WorkMode.PRESENCIAL);
    }

    private static CurrentShift shift(UUID employee, LocalDate date, int startHour) {
        return shift(employee, date, startHour, ShiftStatus.SCHEDULED, null);
    }

    private static CurrentShift shift(UUID employee, LocalDate date, int startHour, ShiftStatus status, UUID cycle) {
        return new CurrentShift(UUID.randomUUID(), employee, date, LocalTime.of(startHour, 0), LocalTime.of(18, 0),
                status, PadraoEscala.COMUM, cycle, 0);
    }
}
