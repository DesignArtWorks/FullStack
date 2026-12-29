package com.escala.authservice.integration;

import com.escala.authservice.entity.Company;
import com.escala.authservice.entity.CyclePublicationStatus;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.Sector;
import com.escala.authservice.entity.ShiftStatus;
import com.escala.authservice.entity.ShiftSwapRequest;
import com.escala.authservice.entity.SwapStatus;
import com.escala.authservice.entity.User;
import com.escala.authservice.entity.WorkShift;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("184-ciclo-escala-diaria: retificar, republicar, prever e desfazer")
class CycleRepublicationHttpIntegrationTest extends AbstractCyclePublicationIntegrationTest {

    @Test
    @DisplayName("SC-002 e FR-014: republicar no meio do mes nao muda dias passados e arquivar mantem a escala")
    void republishesFromTodayOnAndArchiveKeepsShifts() {
        LocalDate nextMonday = monday.plusWeeks(1);
        String cycle = published(List.of(
                work(ana, monday), work(ana, monday.plusDays(1)), work(ana, nextMonday), work(bia, nextMonday)));
        List<UUID> pastIds = active(ana).subList(0, 2).stream().map(WorkShift::getId).toList();
        clock.setTo(nextMonday.atTime(6, 0));

        assertThat(post("/rectify", cycle).status()).isEqualTo(200);
        // Segunda passada sai do ciclo e bia deixa de participar: so o que ainda nao aconteceu muda.
        saveAssignments(token, cycle, List.of(work(ana, nextMonday, "10:00:00", "16:00:00")));
        assertThat(active(ana)).hasSize(3);
        assertThat(active(ana).getLast().getStartTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(active(bia)).hasSize(1);

        HttpResult republished = publish(token, cycle);

        assertThat(republished.status()).as(republished.body()).isEqualTo(200);
        assertThat(republished.json().get("status").asString()).isEqualTo("PUBLICADO");
        assertThat(republished.json().get("publication").get("businessVersion").asInt()).isEqualTo(2);
        assertThat(active(ana)).extracting(WorkShift::getId).hasSize(3).containsAll(pastIds);
        assertThat(active(ana).getLast().getStartTime()).isEqualTo(LocalTime.of(10, 0));
        assertThat(active(bia)).isEmpty();
        assertThat(versions()).containsExactly(CyclePublicationStatus.SUPERSEDED, CyclePublicationStatus.CURRENT);

        List<UUID> before = active(ana).stream().map(WorkShift::getId).toList();
        assertThat(post("/archive", cycle).status()).isEqualTo(200);
        assertThat(active(ana)).extracting(WorkShift::getId).containsExactlyElementsOf(before);
    }

    @Test
    @DisplayName("FR-008: o colaborador ve so os proprios treinamentos e cursos, na versao que valia em cada dia")
    void showsOwnPublishedActivities() {
        LocalDate nextMonday = monday.plusWeeks(1);
        String cycle = published(List.of(
                day(ana, monday, "TR"), day(ana, monday.plusDays(1), "AT"), day(ana, nextMonday, "TR"),
                day(bia, monday, "CU")));
        String anaToken = login("ana@empresa-a.test", "empresa-a");

        HttpResult own = activities(anaToken);
        assertThat(own.status()).as(own.body()).isEqualTo(200);
        assertThat(days(own)).containsExactly(monday + " TR", nextMonday + " TR");
        assertThat(own.json().get(0).get("legendLabel").asString()).isEqualTo("Treinamento");
        assertThat(days(activities(login("bia@empresa-a.test", "empresa-a")))).containsExactly(monday + " CU");
        assertThat(workShiftRepository.count()).isZero();

        clock.setTo(nextMonday.atTime(6, 0));
        post("/rectify", cycle);
        saveAssignments(token, cycle, List.of(day(ana, nextMonday, "CU")));
        assertThat(days(activities(anaToken))).containsExactly(monday + " TR", nextMonday + " TR");

        assertThat(publish(token, cycle).status()).isEqualTo(200);
        assertThat(days(activities(anaToken))).containsExactly(monday + " TR", nextMonday + " CU");

        // Um ciclo novo para o mesmo mes substitui o arquivado para as pessoas que ele alcanca.
        post("/archive", cycle);
        assertThat(days(activities(anaToken))).containsExactly(monday + " TR", nextMonday + " CU");
        String replacement = createCycle(token, null);
        saveAssignments(token, replacement, List.of(day(ana, nextMonday, "F")));
        assertThat(publish(token, replacement).status()).isEqualTo(200);
        assertThat(days(activities(anaToken))).containsExactly(monday + " TR");

        HttpResult tooLong = get("/api/v1/escala/me/atividades?inicio=2000-01-01&fim=2100-01-01", anaToken);
        assertThat(tooLong.status()).isEqualTo(400);
    }

    @Test
    @DisplayName("FR-005: a previa mostra as perdas sem gravar e a publicacao devolve os mesmos numeros")
    void previewListsLossesWithoutWriting() {
        String cycle = published(List.of(
                work(ana, monday), work(ana, monday.plusDays(1)), work(ana, monday.plusDays(2)), work(bia, monday)));
        List<WorkShift> shifts = active(ana);
        edit(shifts.get(0));
        assertThat(send("DELETE", "/api/v1/escala/" + shifts.get(1).getId(), token, null, null).status()).isEqualTo(200);
        requestAndApproveSwap(shifts.get(2), monday.plusDays(3));
        post("/rectify", cycle);
        long rows = workShiftRepository.count();

        HttpResult preview = preview(token, cycle);

        assertThat(preview.status()).as(preview.body()).isEqualTo(200);
        assertThat(preview.json().get("createdShifts").asInt()).isEqualTo(4);
        assertThat(preview.json().get("cancelledShifts").asInt()).isEqualTo(3);
        assertThat(preview.json().get("lostEdits").asInt()).isEqualTo(2);
        assertThat(preview.json().get("cancelledSwaps").asInt()).isEqualTo(1);
        List<String> losses = new ArrayList<>();
        preview.json().get("losses").forEach(loss -> losses.add(
                loss.get("type").asString() + " " + loss.get("employeeName").asString() + " " + loss.get("date").asString()));
        assertThat(losses).containsExactly(
                "EDIT ana " + monday, "REMOVAL ana " + monday.plusDays(1), "SWAP ana " + monday.plusDays(2));
        assertThat(preview.json().get("unlistedLosses").asInt()).isZero();
        assertThat(workShiftRepository.count()).isEqualTo(rows);
        assertThat(publicationRepository.count()).isEqualTo(1);

        HttpResult result = publishPreviewed(cycle, reference(preview));
        assertThat(result.status()).as(result.body()).isEqualTo(200);
        assertThat(result.json().get("publication").get("createdShifts").asInt()).isEqualTo(4);
        assertThat(result.json().get("publication").get("cancelledShifts").asInt()).isEqualTo(3);
        assertThat(result.json().get("publication").get("cancelledSwaps").asInt()).isEqualTo(1);
        assertThat(preview(token, cycle).status()).isEqualTo(409);
    }

    @Test
    @DisplayName("FR-005: mudanca na escala, no ciclo ou no dia depois da previa gera conflito e nada e gravado")
    void stalePreviewIsRefused() {
        WorkShift manual = shift(ana, monday);
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday)));
        String first = reference(preview(token, cycle));
        assertThat(reference(preview(token, cycle))).isEqualTo(first);

        edit(manual);
        assertStale(publishPreviewed(cycle, first));
        String second = reference(preview(token, cycle));
        saveAssignments(token, cycle, List.of(work(ana, monday), day(ana, monday.plusDays(1), "TR")));
        assertStale(publishPreviewed(cycle, second));
        String third = reference(preview(token, cycle));
        clock.setTo(monday.atTime(6, 0));
        assertStale(publishPreviewed(cycle, third));

        assertThat(publicationRepository.count()).isZero();
        assertThat(active(ana)).extracting(WorkShift::getId).containsExactly(manual.getId());
        assertThat(publishPreviewed(cycle, reference(preview(token, cycle))).status()).isEqualTo(200);
    }

    @Test
    @DisplayName("previa e desfazer exigem gestao, empresa e alcance sobre todas as pessoas")
    void previewAndUndoRespectAccess() {
        Company other = persistTenantFixture("empresa-b").company();
        String foreignToken = login("owner@" + other.getSlug() + ".test", other.getSlug());
        User manager = persistUser(company, "gestor@empresa-a.test", "gestor-a", "MANAGER");
        assign(ana, sectorRepository.saveAndFlush(
                Sector.builder().name("Vendas").company(company).manager(manager).build()));
        String scopedToken = login("gestor@empresa-a.test", "empresa-a");
        String employeeToken = login("ana@empresa-a.test", "empresa-a");
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday), work(bia, monday)));

        assertThat(preview(foreignToken, cycle).status()).isIn(400, 403, 404);
        assertThat(preview(scopedToken, cycle).status()).isEqualTo(403);
        assertThat(preview(employeeToken, cycle).status()).isEqualTo(403);

        assertThat(publish(token, cycle).status()).isEqualTo(200);
        assertThat(undo(foreignToken, cycle).status()).isIn(400, 403, 404);
        assertThat(undo(scopedToken, cycle).status()).isEqualTo(403);
        assertThat(undo(employeeToken, cycle).status()).isEqualTo(403);
        assertThat(active(ana)).hasSize(1);
        assertThat(versions()).containsExactly(CyclePublicationStatus.CURRENT);
    }

    @Test
    @DisplayName("Recuperacao: desfazer a primeira publicacao devolve turnos e trocas ao status anterior")
    void undoesFirstPublication() {
        LocalDate otherMonth = month.plusMonths(1).atDay(1).plusDays(9);
        WorkShift manual = shift(ana, monday);
        WorkShift swappedInMonth = shift(ana, monday.plusDays(1));
        String inMonth = requestAndApproveSwap(swappedInMonth, monday.plusDays(2));
        WorkShift swappedOutside = shift(bia, otherMonth);
        String acrossMonths = requestAndApproveSwap(swappedOutside, monday.plusDays(3));
        WorkShift pendingShift = shift(bia, monday);
        ShiftSwapRequest pending = swapRepository.saveAndFlush(ShiftSwapRequest.builder()
                .requester(bia).originalShift(pendingShift).status(SwapStatus.PENDING).build());
        List<String> before = snapshot();
        String cycle = published(List.of(work(ana, monday, "10:00:00", "16:00:00"), work(bia, monday.plusDays(1))));
        assertThat(snapshot()).isNotEqualTo(before);
        assertThat(status(swappedOutside)).isEqualTo(ShiftStatus.SCHEDULED);

        HttpResult undone = undo(token, cycle);

        assertThat(undone.status()).as(undone.body()).isEqualTo(200);
        assertThat(undone.json().get("cycle").get("status").asString()).isEqualTo("RASCUNHO");
        assertThat(undone.json().get("cycle").get("businessVersion").asInt()).isEqualTo(2);
        assertThat(undone.json().get("undoneVersion").asInt()).isEqualTo(1);
        assertThat(undone.json().get("restoredSwaps").asInt()).isEqualTo(3);
        assertThat(undone.json().get("unchangedDays").size()).isZero();
        assertThat(snapshot()).isEqualTo(before);
        assertThat(status(swappedOutside)).isEqualTo(ShiftStatus.CANCELLED);
        assertThat(status(manual)).isEqualTo(ShiftStatus.SCHEDULED);
        assertThat(swap(inMonth).getStatus()).isEqualTo(SwapStatus.EFFECTIVE);
        assertThat(swap(acrossMonths).getStatus()).isEqualTo(SwapStatus.EFFECTIVE);
        assertThat(swap(acrossMonths).getCancellationReason()).isNull();
        assertThat(swap(pending.getId().toString()).getStatus()).isEqualTo(SwapStatus.PENDING);
        assertThat(versions()).containsExactly(CyclePublicationStatus.UNDONE);
        assertThat(auditActions()).containsOnlyOnce("SCHEDULE_CYCLE_PUBLICATION_UNDONE");
        assertThat(undo(token, cycle).status()).isEqualTo(409);

        HttpResult again = publish(token, cycle);
        assertThat(again.status()).as(again.body()).isEqualTo(200);
        assertThat(again.json().get("publication").get("businessVersion").asInt()).isEqualTo(2);
    }

    @Test
    @DisplayName("Recuperacao: desfazer uma retificacao devolve a vigencia a versao anterior, com numero novo a seguir")
    void undoesRepublication() {
        String cycle = published(List.of(work(ana, monday), day(ana, monday.plusDays(1), "TR")));
        List<UUID> first = active(ana).stream().map(WorkShift::getId).toList();
        post("/rectify", cycle);
        saveAssignments(token, cycle, List.of(work(bia, monday)));
        assertThat(publish(token, cycle).status()).isEqualTo(200);
        assertThat(active(ana)).isEmpty();

        HttpResult undone = undo(token, cycle);

        assertThat(undone.status()).as(undone.body()).isEqualTo(200);
        assertThat(undone.json().get("cycle").get("status").asString()).isEqualTo("RETIFICADO");
        assertThat(undone.json().get("cycle").get("businessVersion").asInt()).isEqualTo(3);
        assertThat(undone.json().get("cycle").get("publishedBy").asString()).isEqualTo("owner@empresa-a.test");
        assertThat(active(ana)).extracting(WorkShift::getId).containsExactlyElementsOf(first);
        assertThat(active(bia)).isEmpty();
        assertThat(versions()).containsExactly(CyclePublicationStatus.CURRENT, CyclePublicationStatus.UNDONE);
        assertThat(days(activities(login("ana@empresa-a.test", "empresa-a"))))
                .containsExactly(monday.plusDays(1) + " TR");

        assertThat(publish(token, cycle).json().get("publication").get("businessVersion").asInt()).isEqualTo(3);
        assertThat(undo(token, cycle).status()).isEqualTo(200);
        assertThat(versions()).containsExactly(
                CyclePublicationStatus.CURRENT, CyclePublicationStatus.UNDONE, CyclePublicationStatus.UNDONE);
    }

    @Test
    @DisplayName("Recuperacao: dias passados e o turno ja iniciado ficam como estao e sao listados")
    void undoKeepsPastDays() {
        shift(ana, monday);
        shift(ana, monday.plusDays(2));
        String cycle = published(List.of(work(ana, monday), work(ana, monday.plusDays(1)), work(ana, monday.plusDays(3))));
        List<UUID> created = active(ana).stream().map(WorkShift::getId).toList();
        clock.setTo(monday.plusDays(1).atTime(9, 0));
        punch(ana, monday.plusDays(1));

        HttpResult undone = undo(token, cycle);

        assertThat(undone.status()).as(undone.body()).isEqualTo(200);
        List<String> unchanged = new ArrayList<>();
        undone.json().get("unchangedDays").forEach(item -> unchanged.add(item.get("date").asString()));
        assertThat(unchanged).containsExactly(monday.toString(), monday.plusDays(1).toString());
        assertThat(active(ana)).extracting(WorkShift::getShiftDate)
                .containsExactly(monday, monday.plusDays(1), monday.plusDays(2));
        assertThat(active(ana).subList(0, 2)).extracting(WorkShift::getId).containsExactlyElementsOf(created.subList(0, 2));
    }

    @Test
    @DisplayName("Recuperacao: qualquer mudanca posterior impede desfazer e nada muda")
    void undoIsRefusedAfterLaterChanges() {
        Map<String, Runnable> changes = new LinkedHashMap<>();
        changes.put("turno alterado", () -> edit(active(ana).getFirst()));
        changes.put("turno alterado ", () -> shift(ana, monday.plusDays(4)));
        changes.put("turno alterado  ", () -> send(
                "DELETE", "/api/v1/escala/" + active(ana).getFirst().getId(), token, null, null));
        changes.put("turno alterado   ", () -> move(active(ana).getFirst(), month.plusMonths(1).atDay(10)));
        changes.put("troca aberta ou decidida", () -> swapRepository.saveAndFlush(ShiftSwapRequest.builder()
                .requester(ana).originalShift(active(ana).getFirst()).status(SwapStatus.PENDING).build()));
        changes.put("falta registrada", () -> ownerJdbc().update(
                "insert into absences (id, employee_id, company_id, absence_date) values (gen_random_uuid(), ?, ?, ?)",
                ana.getId(), company.getId(), monday));
        changes.put("ponto registrado", () -> {
            clock.setTo(monday.atTime(6, 0));
            punch(ana, monday);
        });

        changes.forEach((reason, change) -> {
            clock.reset();
            String cycle = published(List.of(work(ana, monday), day(ana, monday.plusDays(4), "F")));
            change.run();
            List<String> before = snapshot();

            HttpResult refused = undo(token, cycle);

            assertThat(refused.status()).as(reason + refused.body()).isEqualTo(409);
            assertThat(refused.json().get("message").asString()).contains(reason.trim(), "ana em ");
            assertThat(snapshot()).isEqualTo(before);
            assertThat(get("/api/v1/scheduling/cycles/" + cycle, token).json().get("status").asString())
                    .isEqualTo("PUBLICADO");
            post("/archive", cycle);
            assertThat(undo(token, cycle).status()).isEqualTo(409);
            ownerJdbc().update("delete from shift_swap_requests");
            ownerJdbc().update("delete from absences");
            ownerJdbc().update("delete from work_shifts");
        });
    }

    @Test
    @DisplayName("Recuperacao: recusa em retificacao e quando uma troca a devolver envolve dia ja passado")
    void undoIsRefusedForRectifiedCycleAndPastSwap() {
        requestAndApproveSwap(shift(ana, monday), monday.plusDays(4));
        String cycle = published(List.of(work(ana, monday.plusDays(2))));
        clock.setTo(monday.plusDays(1).atTime(6, 0));

        HttpResult pastSwap = undo(token, cycle);
        assertThat(pastSwap.status()).isEqualTo(409);
        assertThat(pastSwap.json().get("message").asString()).contains("trocas com um dia que ja passou");

        post("/rectify", cycle);
        assertThat(undo(token, cycle).status()).isEqualTo(409);
        assertThat(versions()).containsExactly(CyclePublicationStatus.CURRENT);
    }

    @Test
    @DisplayName("Recuperacao: nao devolve dias que outro ciclo publicou depois")
    void undoIsRefusedWhenAnotherCycleTookTheDay() {
        String first = createCycle(token, UUID.randomUUID());
        saveAssignments(token, first, List.of(work(ana, monday), work(bia, monday)));
        publish(token, first);
        post("/rectify", first);
        saveAssignments(token, first, List.of(work(bia, monday)));
        assertThat(publish(token, first).status()).isEqualTo(200);
        String second = createCycle(token, UUID.randomUUID());
        saveAssignments(token, second, List.of(day(ana, monday, "TR")));
        assertThat(publish(token, second).status()).isEqualTo(200);

        HttpResult refused = undo(token, first);

        assertThat(refused.status()).isEqualTo(409);
        assertThat(refused.json().get("message").asString()).contains("outro ciclo publicado", "ana em ");
        assertThat(active(ana)).isEmpty();
    }

    private String published(List<Map<String, Object>> assignments) {
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, assignments);
        HttpResult result = publish(token, cycle);
        assertThat(result.status()).as(result.body()).isEqualTo(200);
        return cycle;
    }

    private HttpResult preview(String authToken, String cycle) {
        return get("/api/v1/scheduling/cycles/" + cycle + "/publication-preview", authToken);
    }

    private static String reference(HttpResult preview) {
        assertThat(preview.status()).as(preview.body()).isEqualTo(200);
        return preview.json().get("reference").asString();
    }

    private HttpResult publishPreviewed(String cycle, String reference) {
        return post("/api/v1/scheduling/cycles/" + cycle + "/publish", token, Map.of("previewReference", reference));
    }

    private static void assertStale(HttpResult result) {
        assertThat(result.status()).as(result.body()).isEqualTo(409);
        assertThat(result.json().get("code").asString()).isEqualTo("PUBLICATION_PREVIEW_STALE");
    }

    private HttpResult undo(String authToken, String cycle) {
        return post("/api/v1/scheduling/cycles/" + cycle + "/undo-publication", authToken, null);
    }

    private HttpResult activities(String authToken) {
        return get("/api/v1/escala/me/atividades?inicio=" + month.atDay(1) + "&fim=" + month.atEndOfMonth(), authToken);
    }

    private static List<String> days(HttpResult activities) {
        List<String> days = new ArrayList<>();
        activities.json().forEach(item ->
                days.add(item.get("date").asString() + " " + item.get("legendCode").asString()));
        return days;
    }

    private void edit(WorkShift shift) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("startTime", "09:00:00");
        body.put("endTime", "17:00:00");
        assertThat(send("PUT", "/api/v1/escala/" + shift.getId(), token, body, null).status()).isEqualTo(200);
    }

    private void move(WorkShift shift, LocalDate date) {
        assertThat(send("PUT", "/api/v1/escala/" + shift.getId(), token,
                Map.of("dates", List.of(date.toString())), null).status()).isEqualTo(200);
    }

    private void punch(Employee employee, LocalDate date) {
        jdbcTemplate.update("""
                insert into time_records (id, user_id, company_id, record_time, type)
                values (gen_random_uuid(), ?, ?, ?, 'ENTRY')
                """, employee.getUser().getId(), company.getId(),
                date.atTime(5, 55).atZone(ZONE).toOffsetDateTime());
    }

    /** Turnos ativos e trocas, para comparar antes e depois. */
    private List<String> snapshot() {
        return jdbcTemplate.queryForList("""
                select 'turno ' || id || ' ' || shift_date || ' ' || start_time || ' ' || end_time || ' ' || status
                from work_shifts where status <> 'CANCELLED'
                union all
                select 'troca ' || id || ' ' || status || ' ' || coalesce(cancellation_reason, '')
                from shift_swap_requests
                order by 1
                """, String.class);
    }

    private List<CyclePublicationStatus> versions() {
        return publicationRepository.findAll().stream()
                .sorted(Comparator.comparingInt(ScheduleCyclePublication::getBusinessVersion))
                .map(ScheduleCyclePublication::getStatus).toList();
    }

    private ShiftStatus status(WorkShift shift) {
        return workShiftRepository.findById(shift.getId()).orElseThrow().getStatus();
    }

    private ShiftSwapRequest swap(String id) {
        return swapRepository.findById(UUID.fromString(id)).orElseThrow();
    }
}
