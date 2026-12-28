package com.escala.authservice.integration;

import com.escala.authservice.entity.Company;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.ScheduleCyclePublication;
import com.escala.authservice.entity.Sector;
import com.escala.authservice.entity.ShiftStatus;
import com.escala.authservice.entity.ShiftSwapRequest;
import com.escala.authservice.entity.SwapStatus;
import com.escala.authservice.entity.User;
import com.escala.authservice.entity.WorkMode;
import com.escala.authservice.entity.WorkShift;
import com.escala.authservice.repository.AuditLogRepository;
import com.escala.authservice.repository.ScheduleCyclePublicationRepository;
import com.escala.authservice.repository.SectorRepository;
import com.escala.authservice.repository.ShiftSwapRequestRepository;
import com.escala.authservice.repository.WorkShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("184-ciclo-escala-diaria: publicar o ciclo grava a escala diaria")
class CycleShiftPublicationHttpIntegrationTest extends AbstractHttpIntegrationTest {
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @Autowired
    private WorkShiftRepository workShiftRepository;
    @Autowired
    private ShiftSwapRequestRepository swapRepository;
    @Autowired
    private SectorRepository sectorRepository;
    @Autowired
    private ScheduleCyclePublicationRepository publicationRepository;
    @Autowired
    private AuditLogRepository auditLogRepository;

    private final YearMonth month = YearMonth.now(ZONE).plusMonths(1);
    private final LocalDate monday = month.atDay(1).with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY));

    private Company company;
    private Employee ana;
    private Employee bia;
    private String token;

    @BeforeEach
    void seed() {
        jdbcTemplate.execute("TRUNCATE TABLE audit_logs, operational_capacities RESTART IDENTITY CASCADE");
        company = persistTenantFixture("empresa-a").company();
        ana = person(company, "ana");
        bia = person(company, "bia");
        token = login("owner@empresa-a.test", "empresa-a");
    }

    @Test
    @DisplayName("SC-001: gestor e colaborador veem exatamente os turnos do ciclo, com horario padrao e ajuste do dia")
    void publishesShiftsVisibleToManagerAndEmployee() {
        // A tela monta a grade com o identificador publico devolvido por esta rota.
        HttpResult people = get("/api/v1/escala/usuarios", token);
        assertThat(people.body()).contains(ana.getPublicId().toString());

        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(
                work(ana, monday),
                work(ana, monday.plusDays(1), "10:00:00", "16:00:00"),
                day(ana, monday.plusDays(2), "F"),
                day(ana, monday.plusDays(3), "TR")));

        HttpResult published = publish(token, cycle);

        assertThat(published.status()).as(published.body()).isEqualTo(200);
        assertThat(published.json().get("publication").get("createdShifts").asInt()).isEqualTo(2);
        assertThat(active(ana)).extracting(WorkShift::getShiftDate).containsExactly(monday, monday.plusDays(1));
        assertThat(active(ana)).extracting(WorkShift::getStartTime)
                .containsExactly(LocalTime.of(8, 0), LocalTime.of(10, 0));

        String range = "?inicio=" + month.atDay(1) + "&fim=" + month.atEndOfMonth();
        HttpResult own = get("/api/v1/escala/me" + range, login("ana@empresa-a.test", "empresa-a"));
        HttpResult managers = get("/api/v1/escala" + range, token);
        assertThat(own.status()).as(own.body()).isEqualTo(200);
        assertThat(own.json().size()).isEqualTo(2);
        assertThat(managers.json().size()).isEqualTo(2);
        assertThat(auditActions()).containsOnlyOnce("SCHEDULE_CYCLE_PUBLISHED");
    }

    @Test
    @DisplayName("FR-003 e FR-004: edicoes e trocas sao substituidas, guardadas no historico e saem das listas")
    void replacesManualShiftsAndSwaps() {
        WorkShift manual = shift(ana, monday.plusDays(4));
        WorkShift original = shift(ana, monday.plusDays(1));
        String swapId = requestAndApproveSwap(original, monday.plusDays(2));
        WorkShift pendingShift = shift(bia, monday);
        ShiftSwapRequest pending = swapRepository.saveAndFlush(ShiftSwapRequest.builder()
                .requester(bia).originalShift(pendingShift).status(SwapStatus.PENDING).build());
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday), work(ana, monday.plusDays(1)), work(bia, monday)));

        HttpResult published = publish(token, cycle);

        assertThat(published.status()).as(published.body()).isEqualTo(200);
        assertThat(published.json().get("publication").get("cancelledShifts").asInt()).isEqualTo(3);
        assertThat(published.json().get("publication").get("cancelledSwaps").asInt()).isEqualTo(2);
        assertThat(active(ana)).extracting(WorkShift::getShiftDate).containsExactly(monday, monday.plusDays(1));
        assertThat(active(bia)).extracting(WorkShift::getShiftDate).containsExactly(monday);

        WorkShift history = workShiftRepository.findById(manual.getId()).orElseThrow();
        assertThat(history.getStatus()).isEqualTo(ShiftStatus.CANCELLED);
        assertThat(history.getStatusBeforeCancellation()).isEqualTo(ShiftStatus.SCHEDULED);
        assertThat(history.getCancelledByPublication()).isNotNull();
        ShiftSwapRequest undone = swapRepository.findById(UUID.fromString(swapId)).orElseThrow();
        assertThat(undone.getStatus()).isEqualTo(SwapStatus.CANCELLED);
        assertThat(undone.getStatusBeforeCancellation()).isEqualTo(SwapStatus.EFFECTIVE);
        assertThat(undone.getCancellationReason()).isNotBlank();
        assertThat(swapRepository.findById(pending.getId()).orElseThrow().getStatus()).isEqualTo(SwapStatus.CANCELLED);

        HttpResult list = get("/api/v1/escala?inicio=" + month.atDay(1) + "&fim=" + month.atEndOfMonth(), token);
        assertThat(list.body()).doesNotContain(manual.getId().toString());
        HttpResult summary = get("/api/v1/schedules/dashboard-summary?year=" + month.getYear()
                + "&month=" + month.getMonthValue(), token);
        assertThat(summary.json().get("shiftsInMonth").asInt()).isEqualTo(3);
    }

    @Test
    @DisplayName("SC-004: repetir a publicacao nao muda turnos, trocas nem auditoria")
    void repeatedPublicationHasNoEffect() {
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday)));
        publish(token, cycle);
        List<UUID> before = workShiftRepository.findAll().stream().map(WorkShift::getId).toList();
        shift(bia, monday);

        HttpResult again = publish(token, cycle);

        assertThat(again.status()).isEqualTo(200);
        assertThat(again.json().get("publication").get("createdShifts").asInt()).isEqualTo(1);
        assertThat(workShiftRepository.findAll()).extracting(WorkShift::getId).hasSize(2).containsAll(before);
        assertThat(publicationRepository.count()).isEqualTo(1);
        assertThat(auditActions()).containsOnlyOnce("SCHEDULE_CYCLE_PUBLISHED");
    }

    @Test
    @DisplayName("SC-003: falha no fim da gravacao desfaz ciclo, turnos, trocas, copia e auditoria")
    void failureRollsEverythingBack() {
        Sector sector = sector(company, "Recepcao", 1);
        assign(ana, sector);
        assign(bia, sector);
        WorkShift original = shift(ana, monday.plusDays(1));
        ShiftSwapRequest swap = swapRepository.saveAndFlush(ShiftSwapRequest.builder()
                .requester(ana).originalShift(original).status(SwapStatus.PENDING).build());
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday), work(bia, monday)));

        // A lotacao e conferida depois de gravar cancelamentos e turnos novos.
        HttpResult refused = publish(token, cycle);

        assertThat(refused.status()).isEqualTo(409);
        assertThat(refused.json().get("message").asString()).contains("Lotacao", "Recepcao");
        assertThat(get("/api/v1/scheduling/cycles/" + cycle, token).json().get("status").asString()).isEqualTo("RASCUNHO");
        assertThat(workShiftRepository.findAll()).singleElement()
                .satisfies(shift -> assertThat(shift.getStatus()).isEqualTo(ShiftStatus.SCHEDULED));
        assertThat(swapRepository.findById(swap.getId()).orElseThrow().getStatus()).isEqualTo(SwapStatus.PENDING);
        assertThat(publicationRepository.count()).isZero();
        assertThat(auditActions()).doesNotContain("SCHEDULE_CYCLE_PUBLISHED");
    }

    @Test
    @DisplayName("SC-005: publicar em uma empresa nao altera a outra")
    void keepsOtherCompanyUntouched() {
        Company other = persistTenantFixture("empresa-b").company();
        Employee carla = person(other, "carla");
        WorkShift foreign = shift(carla, monday);
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday)));
        String otherToken = login("owner@empresa-b.test", "empresa-b");

        HttpResult foreignAssignment = patch("/api/v1/scheduling/cycles/" + cycle + "/assignments", token,
                assignmentsBody(List.of(work(carla, monday))));
        HttpResult foreignPublish = publish(otherToken, cycle);
        HttpResult published = publish(token, cycle);

        assertThat(foreignAssignment.status()).isEqualTo(400);
        assertThat(foreignPublish.status()).isIn(400, 403, 404);
        assertThat(published.status()).as(published.body()).isEqualTo(200);
        assertThat(workShiftRepository.findById(foreign.getId()).orElseThrow().getStatus()).isEqualTo(ShiftStatus.SCHEDULED);
        assertThat(active(carla)).hasSize(1);
        assertThat(publicationRepository.findAll()).extracting(this::companyOf).containsOnly(company.getId());
    }

    @Test
    @DisplayName("FR-013: gestor sem alcance sobre uma das pessoas nao publica")
    void scopedManagerNeedsAccessToEveryone() {
        User manager = persistUser(company, "gestor@empresa-a.test", "gestor-a", "MANAGER");
        assign(ana, sectorRepository.saveAndFlush(
                Sector.builder().name("Vendas").company(company).manager(manager).build()));
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday), work(bia, monday)));

        HttpResult refused = publish(login("gestor@empresa-a.test", "empresa-a"), cycle);

        assertThat(refused.status()).isEqualTo(403);
        assertThat(workShiftRepository.count()).isZero();
    }

    @Test
    @DisplayName("FR-009 e FR-010: sem horario ou com jornada invalida a publicacao e recusada com o motivo")
    void refusesMissingTimeAndLaborViolations() {
        String cycle = createCycle(token, null);
        Map<String, Object> withoutDefault = new LinkedHashMap<>();
        withoutDefault.put("assignments", List.of(work(ana, monday)));
        assertThat(patch("/api/v1/scheduling/cycles/" + cycle + "/assignments", token, withoutDefault).status()).isEqualTo(200);

        HttpResult missingTime = publish(token, cycle);
        assertThat(missingTime.status()).isEqualTo(409);
        assertThat(missingTime.json().get("message").asString()).contains("horario");

        saveAssignments(token, cycle, List.of(work(ana, monday, "08:00:00", "17:00:00"),
                work(ana, monday.plusDays(1), "02:00:00", "07:00:00")));
        HttpResult shortRest = publish(token, cycle);
        assertThat(shortRest.status()).isEqualTo(409);
        assertThat(shortRest.json().get("message").asString()).contains("11 horas");
        assertThat(workShiftRepository.count()).isZero();
    }

    @Test
    @DisplayName("FR-012: a mesma pessoa no mesmo dia em dois ciclos publicados e recusada")
    void refusesSamePersonAndDayInTwoCycles() {
        String first = createCycle(token, UUID.randomUUID());
        saveAssignments(token, first, List.of(work(ana, monday)));
        assertThat(publish(token, first).status()).isEqualTo(200);
        String second = createCycle(token, UUID.randomUUID());
        saveAssignments(token, second, List.of(work(ana, monday), work(ana, monday.plusDays(1))));

        HttpResult refused = publish(token, second);
        assertThat(refused.status()).isEqualTo(409);

        saveAssignments(token, second, List.of(work(ana, monday.plusDays(1))));
        assertThat(publish(token, second).status()).isEqualTo(200);
        assertThat(active(ana)).extracting(WorkShift::getShiftDate).containsExactly(monday, monday.plusDays(1));
    }

    @Test
    @DisplayName("FR-012: retificacao em edicao nao ocupa dias; so conta a versao publicada")
    void rectificationDraftDoesNotBlockOtherCycles() {
        LocalDate tuesday = monday.plusDays(1);
        String first = createCycle(token, UUID.randomUUID());
        saveAssignments(token, first, List.of(work(ana, monday)));
        assertThat(publish(token, first).status()).isEqualTo(200);
        HttpResult rectified = post("/api/v1/scheduling/cycles/" + first + "/rectify", token, Map.of());
        assertThat(rectified.status()).as(rectified.body()).isEqualTo(200);
        saveAssignments(token, first, List.of(work(ana, tuesday)));

        String second = createCycle(token, UUID.randomUUID());
        saveAssignments(token, second, List.of(day(ana, monday, "F")));
        assertThat(publish(token, second).status()).isEqualTo(409);

        saveAssignments(token, second, List.of(work(ana, tuesday)));
        HttpResult published = publish(token, second);
        assertThat(published.status()).as(published.body()).isEqualTo(200);
        assertThat(active(ana)).extracting(WorkShift::getShiftDate).containsExactly(monday, tuesday);
    }

    @Test
    @DisplayName("FR-011: geracao automatica e recusada em mes com ciclo publicado")
    void refusesGenerationInPublishedMonth() {
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday)));
        publish(token, cycle);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("year", month.getYear());
        body.put("month", month.getMonthValue());
        body.put("startTime", "08:00:00");
        body.put("endTime", "12:00:00");
        body.put("workMode", "PRESENCIAL");
        HttpResult generated = post("/api/v1/schedules/generate", token, body);

        assertThat(generated.status()).as(generated.body()).isEqualTo(409);
        assertThat(workShiftRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("publicacoes simultaneas gravam uma unica vez, sem erro interno")
    void parallelPublicationsApplyOnce() throws Exception {
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(work(ana, monday), work(bia, monday)));

        ExecutorService pool = Executors.newFixedThreadPool(6);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<HttpResult>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < 6; i++) {
                Callable<HttpResult> call = () -> {
                    start.await();
                    return publish(token, cycle);
                };
                futures.add(pool.submit(call));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<HttpResult> future : futures) {
                statuses.add(future.get().status());
            }
            assertThat(statuses).contains(200).allMatch(status -> status == 200 || status == 409);
        } finally {
            pool.shutdownNow();
        }
        assertThat(workShiftRepository.count()).isEqualTo(2);
        assertThat(publicationRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("troca desfeita entre meses: o turno devolvido respeita lotacao e descanso")
    void restoredShiftRespectsSeatsAndRest() {
        Sector sector = sector(company, "Atendimento", 1);
        assign(ana, sector);
        assign(bia, sector);
        LocalDate nextMonth = month.plusMonths(1).atDay(1).with(TemporalAdjusters.firstInMonth(DayOfWeek.WEDNESDAY));
        WorkShift original = shift(ana, nextMonth);
        requestAndApproveSwap(original, monday);
        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(day(ana, monday, "F")));

        WorkShift seatTaken = shift(bia, nextMonth);
        HttpResult full = publish(token, cycle);
        assertThat(full.status()).as(full.body()).isEqualTo(409);
        assertThat(full.body()).contains("Lotacao presencial");
        workShiftRepository.deleteById(seatTaken.getId());

        WorkShift lateShift = workShiftRepository.saveAndFlush(WorkShift.builder()
                .employee(ana).shiftDate(nextMonth.minusDays(1)).startTime(LocalTime.of(17, 0)).endTime(LocalTime.of(23, 0))
                .status(ShiftStatus.SCHEDULED).workMode(WorkMode.PRESENCIAL).build());
        HttpResult noRest = publish(token, cycle);
        assertThat(noRest.status()).as(noRest.body()).isEqualTo(409);
        assertThat(noRest.body()).contains("Regra de jornada");
        workShiftRepository.deleteById(lateShift.getId());

        HttpResult published = publish(token, cycle);
        assertThat(published.status()).as(published.body()).isEqualTo(200);
        assertThat(workShiftRepository.findById(original.getId()).orElseThrow().getStatus())
                .isEqualTo(ShiftStatus.SCHEDULED);
        assertThat(active(ana)).isEmpty();
    }

    @Test
    @DisplayName("#199: turno de funcionario com setor pode ser editado, cancelado e trocado")
    void sectorEmployeeShiftsCanChange() {
        assign(ana, sector(company, "Atendimento", null));
        WorkShift edited = shift(ana, monday);
        WorkShift swapped = shift(ana, monday.plusDays(1));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("startTime", "09:00:00");
        body.put("endTime", "17:00:00");
        HttpResult update = send("PUT", "/api/v1/escala/" + edited.getId(), token, body, null);
        assertThat(update.status()).as(update.body()).isEqualTo(200);
        requestAndApproveSwap(swapped, monday.plusDays(3));
        HttpResult cancel = send("DELETE", "/api/v1/escala/" + edited.getId(), token, null, null);

        assertThat(cancel.status()).as(cancel.body()).isBetween(200, 204);
        assertThat(active(ana)).extracting(WorkShift::getShiftDate).containsExactly(monday.plusDays(3));
    }

    @Test
    @DisplayName("capacidade minima: recusa a reducao e aceita a publicacao que mantem a cobertura")
    void minimumCapacityIsCheckedOnTheFinalResult() {
        Sector sector = sector(company, "Portaria", null);
        assign(ana, sector);
        jdbcTemplate.update("""
                insert into operational_capacities
                (id, active, day_of_week, start_time, end_time, min_employees_required, company_id, target_id, target_type)
                values (gen_random_uuid(), true, 1, '00:00', '23:59', 1, ?, ?, 'SECTOR')
                """, company.getId(), sector.getId());
        WorkShift only = shift(ana, monday);

        HttpResult cancel = send("DELETE", "/api/v1/escala/" + only.getId(), token, null, null);
        assertThat(cancel.status()).as(cancel.body()).isEqualTo(409);

        String cycle = createCycle(token, null);
        saveAssignments(token, cycle, List.of(day(ana, monday, "F")));
        assertThat(publish(token, cycle).status()).isEqualTo(409);
        assertThat(active(ana)).extracting(WorkShift::getId).containsExactly(only.getId());

        saveAssignments(token, cycle, List.of(work(ana, monday)));
        HttpResult published = publish(token, cycle);
        assertThat(published.status()).as(published.body()).isEqualTo(200);
        assertThat(active(ana)).extracting(WorkShift::getId).hasSize(1).doesNotContain(only.getId());
    }

    private Employee person(Company owner, String key) {
        String email = key + "@" + owner.getSlug() + ".test";
        User user = persistUser(owner, email, key + "-" + owner.getSlug(), "USER");
        return persistEmployee(owner, user, email, key);
    }

    private Sector sector(Company owner, String name, Integer maxSeats) {
        return sectorRepository.saveAndFlush(Sector.builder().name(name).company(owner).maxSeats(maxSeats).build());
    }

    private void assign(Employee employee, Sector sector) {
        employee.setSector(sector);
        employeeRepository.saveAndFlush(employee);
    }

    private WorkShift shift(Employee employee, LocalDate date) {
        return workShiftRepository.saveAndFlush(WorkShift.builder()
                .employee(employee).shiftDate(date).startTime(LocalTime.of(8, 0)).endTime(LocalTime.of(17, 0))
                .status(ShiftStatus.SCHEDULED).workMode(WorkMode.PRESENCIAL).build());
    }

    private String requestAndApproveSwap(WorkShift original, LocalDate compensationDate) {
        ShiftSwapRequest swap = swapRepository.saveAndFlush(ShiftSwapRequest.builder()
                .requester(original.getEmployee()).originalShift(original)
                .compensationDate(compensationDate).status(SwapStatus.PENDING).build());
        Map<String, Object> decision = new LinkedHashMap<>();
        decision.put("approved", true);
        decision.put("adminComments", "ok");
        HttpResult approved = patch("/api/v1/schedules/swap-requests/" + swap.getId() + "/decision", token, decision);
        assertThat(approved.status()).as(approved.body()).isEqualTo(200);
        return swap.getId().toString();
    }

    private List<WorkShift> active(Employee employee) {
        return workShiftRepository.findRelatedActiveShiftsForLaborRules(
                employee.getId(), employee.getCompany().getId(), month.atDay(1), month.atEndOfMonth(), null);
    }

    private List<String> auditActions() {
        return auditLogRepository.findAll().stream().map(entry -> entry.getAction()).toList();
    }

    private UUID companyOf(ScheduleCyclePublication publication) {
        return jdbcTemplate.queryForObject(
                "select company_id from schedule_cycle_publications where id = ?", UUID.class, publication.getId());
    }

    private String createCycle(String authToken, UUID unitId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("year", month.getYear());
        body.put("month", month.getMonthValue());
        body.put("timezone", ZONE.getId());
        body.put("unitId", unitId == null ? null : unitId.toString());
        HttpResult created = post("/api/v1/scheduling/cycles", authToken, body);
        assertThat(created.status()).as(created.body()).isEqualTo(200);
        return created.json().get("id").asString();
    }

    private Map<String, Object> assignmentsBody(List<Map<String, Object>> assignments) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("defaultStartTime", "08:00:00");
        body.put("defaultEndTime", "17:00:00");
        body.put("assignments", assignments);
        return body;
    }

    private void saveAssignments(String authToken, String cycle, List<Map<String, Object>> assignments) {
        HttpResult saved = patch("/api/v1/scheduling/cycles/" + cycle + "/assignments", authToken, assignmentsBody(assignments));
        assertThat(saved.status()).as(saved.body()).isEqualTo(200);
    }

    private HttpResult publish(String authToken, String cycle) {
        return post("/api/v1/scheduling/cycles/" + cycle + "/publish", authToken, null);
    }

    private static Map<String, Object> work(Employee employee, LocalDate date) {
        return day(employee, date, "T");
    }

    private static Map<String, Object> work(Employee employee, LocalDate date, String start, String end) {
        Map<String, Object> item = day(employee, date, "T");
        item.put("startTime", start);
        item.put("endTime", end);
        return item;
    }

    private static Map<String, Object> day(Employee employee, LocalDate date, String legend) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("employeeId", employee.getPublicId().toString());
        item.put("date", date.toString());
        item.put("legendCode", legend);
        return item;
    }
}
