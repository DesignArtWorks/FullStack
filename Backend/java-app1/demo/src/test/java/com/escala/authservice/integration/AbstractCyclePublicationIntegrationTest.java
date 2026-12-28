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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Base dos testes HTTP do ciclo mensal: duas pessoas, um gestor e um relogio que pode avancar dentro do mes. */
@Import(AbstractCyclePublicationIntegrationTest.ClockConfiguration.class)
abstract class AbstractCyclePublicationIntegrationTest extends AbstractHttpIntegrationTest {
    protected static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    @Autowired
    protected AdjustableClock clock;
    @Autowired
    protected WorkShiftRepository workShiftRepository;
    @Autowired
    protected ShiftSwapRequestRepository swapRepository;
    @Autowired
    protected SectorRepository sectorRepository;
    @Autowired
    protected ScheduleCyclePublicationRepository publicationRepository;
    @Autowired
    protected AuditLogRepository auditLogRepository;

    protected final YearMonth month = YearMonth.now(ZONE).plusMonths(1);
    protected final LocalDate monday = month.atDay(1).with(TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY));

    protected Company company;
    protected Employee ana;
    protected Employee bia;
    protected String token;

    @BeforeEach
    void seed() {
        clock.reset();
        jdbcTemplate.execute("TRUNCATE TABLE audit_logs, operational_capacities RESTART IDENTITY CASCADE");
        company = persistTenantFixture("empresa-a").company();
        ana = person(company, "ana");
        bia = person(company, "bia");
        token = login("owner@empresa-a.test", "empresa-a");
    }

    protected Employee person(Company owner, String key) {
        String email = key + "@" + owner.getSlug() + ".test";
        User user = persistUser(owner, email, key + "-" + owner.getSlug(), "USER");
        return persistEmployee(owner, user, email, key);
    }

    protected Sector sector(Company owner, String name, Integer maxSeats) {
        return sectorRepository.saveAndFlush(Sector.builder().name(name).company(owner).maxSeats(maxSeats).build());
    }

    protected void assign(Employee employee, Sector sector) {
        employee.setSector(sector);
        employeeRepository.saveAndFlush(employee);
    }

    protected WorkShift shift(Employee employee, LocalDate date) {
        return workShiftRepository.saveAndFlush(WorkShift.builder()
                .employee(employee).shiftDate(date).startTime(LocalTime.of(8, 0)).endTime(LocalTime.of(17, 0))
                .status(ShiftStatus.SCHEDULED).workMode(WorkMode.PRESENCIAL).build());
    }

    protected String requestAndApproveSwap(WorkShift original, LocalDate compensationDate) {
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

    protected List<WorkShift> active(Employee employee) {
        return workShiftRepository.findRelatedActiveShiftsForLaborRules(
                employee.getId(), employee.getCompany().getId(), month.atDay(1), month.atEndOfMonth(), null);
    }

    protected List<String> auditActions() {
        return auditLogRepository.findAll().stream().map(entry -> entry.getAction()).toList();
    }

    protected UUID companyOf(ScheduleCyclePublication publication) {
        return jdbcTemplate.queryForObject(
                "select company_id from schedule_cycle_publications where id = ?", UUID.class, publication.getId());
    }

    protected String createCycle(String authToken, UUID unitId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("year", month.getYear());
        body.put("month", month.getMonthValue());
        body.put("timezone", ZONE.getId());
        body.put("unitId", unitId == null ? null : unitId.toString());
        HttpResult created = post("/api/v1/scheduling/cycles", authToken, body);
        assertThat(created.status()).as(created.body()).isEqualTo(200);
        return created.json().get("id").asString();
    }

    protected Map<String, Object> assignmentsBody(List<Map<String, Object>> assignments) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("defaultStartTime", "08:00:00");
        body.put("defaultEndTime", "17:00:00");
        body.put("assignments", assignments);
        return body;
    }

    protected void saveAssignments(String authToken, String cycle, List<Map<String, Object>> assignments) {
        HttpResult saved = patch("/api/v1/scheduling/cycles/" + cycle + "/assignments", authToken, assignmentsBody(assignments));
        assertThat(saved.status()).as(saved.body()).isEqualTo(200);
    }

    protected HttpResult publish(String authToken, String cycle) {
        return post("/api/v1/scheduling/cycles/" + cycle + "/publish", authToken, null);
    }

    protected HttpResult post(String path, String cycle) {
        return post("/api/v1/scheduling/cycles/" + cycle + path, token, null);
    }

    protected static Map<String, Object> work(Employee employee, LocalDate date) {
        return day(employee, date, "T");
    }

    protected static Map<String, Object> work(Employee employee, LocalDate date, String start, String end) {
        Map<String, Object> item = day(employee, date, "T");
        item.put("startTime", start);
        item.put("endTime", end);
        return item;
    }

    protected static Map<String, Object> day(Employee employee, LocalDate date, String legend) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("employeeId", employee.getPublicId().toString());
        item.put("date", date.toString());
        item.put("legendCode", legend);
        return item;
    }

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        AdjustableClock adjustableClock() {
            return new AdjustableClock();
        }
    }

    /** Relogio usado pelo calculo da publicacao. Autenticacao e banco continuam na hora real. */
    static class AdjustableClock extends Clock {
        private volatile Instant fixed;

        void setTo(LocalDateTime dateTime) {
            fixed = dateTime.atZone(ZONE).toInstant();
        }

        void reset() {
            fixed = null;
        }

        @Override
        public Instant instant() {
            return fixed == null ? Instant.now() : fixed;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }
    }
}
