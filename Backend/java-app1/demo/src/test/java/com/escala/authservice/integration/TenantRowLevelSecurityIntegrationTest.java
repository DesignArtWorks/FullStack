package com.escala.authservice.integration;

import com.escala.authservice.config.RuntimeDatabaseRoleVerifier;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.ShiftSwapRequest;
import com.escala.authservice.entity.WorkShift;
import com.escala.authservice.repository.ShiftSwapRequestRepository;
import com.escala.authservice.repository.WorkShiftRepository;
import com.escala.authservice.security.TenantAccessScope;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** CON-03: o PostgreSQL recusa sozinho o cruzamento de empresas, inclusive em SQL nativo. */
@DisplayName("PostgreSQL: RLS e vinculos por empresa")
class TenantRowLevelSecurityIntegrationTest extends AbstractIntegrationTest {

    /** Sem dados de empresa. Tabela nova precisa de politica ou de uma decisao registrada aqui. */
    private static final List<String> GLOBAL_TABLES = List.of(
            "contact_messages", "flyway_schema_history", "marketing_leads", "roles", "stripe_processed_events");

    @Autowired
    private WorkShiftRepository workShiftRepository;
    @Autowired
    private ShiftSwapRequestRepository swapRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private TenantFixture tenantA;
    private TenantFixture tenantB;
    private WorkShift shiftA;
    private WorkShift shiftB;
    private ShiftSwapRequest swapB;

    @BeforeEach
    void createTenants() {
        tenantA = persistTenantFixture("tenant-a");
        tenantB = persistTenantFixture("tenant-b");
        shiftA = persistShift(tenantA.employee());
        shiftB = persistShift(tenantB.employee());
        swapB = swapRepository.saveAndFlush(ShiftSwapRequest.builder()
                .requester(tenantB.employee()).originalShift(shiftB).build());
    }

    @Autowired
    @Qualifier("demoAccountGuard")
    private SmartInitializingSingleton guard;

    @Test
    void startupGuardSeesDemoWithoutLeakingSystemScope() {
        var demo = persistCompany("escala-demo");
        persistUser(demo, "admin@escala.local", "demo-admin", "ADMIN");
        closeFixtureAccess();
        assertThat(jdbcTemplate.queryForObject("select count(*) from users", Long.class)).isZero();

        assertThatThrownBy(guard::afterSingletonsInstantiated)
                .isInstanceOf(IllegalStateException.class).hasMessageStartingWith("DEMO_ACCOUNT_PRESENT");

        assertThat(TenantAccessScope.current().mode()).isEqualTo(TenantAccessScope.Mode.NONE);
        assertThat(jdbcTemplate.queryForObject("select count(*) from users", Long.class)).isZero();
        authenticateAs(tenantA, "OWNER");
        assertThat(jdbcTemplate.queryForList("select company_id from users", UUID.class))
                .containsOnly(tenantA.company().getId());
    }

    @Test
    void everyTableIsProtectedOrExplicitlyGlobal() {
        List<String> unprotected = ownerJdbc().queryForList("""
                select c.relname from pg_class c
                where c.relnamespace = 'public'::regnamespace and c.relkind in ('r', 'p')
                  and not (c.relrowsecurity and exists (select 1 from pg_policy p where p.polrelid = c.oid))
                order by c.relname
                """, String.class);

        assertThat(unprotected).containsExactlyElementsOf(GLOBAL_TABLES);
    }

    @Test
    void nativeSqlSeesOnlyTheAuthenticatedTenant() {
        for (TenantFixture tenant : List.of(tenantA, tenantB, tenantA)) {
            authenticateAs(tenant, "OWNER");
            for (String table : List.of("users", "employees", "work_shifts")) {
                assertThat(jdbcTemplate.queryForList("select company_id from " + table, UUID.class))
                        .as(table).containsExactly(tenant.company().getId());
            }
            assertThat(jdbcTemplate.queryForList("select id from companies", UUID.class))
                    .containsExactly(tenant.company().getId());
            assertThat(jdbcTemplate.queryForObject("select count(*) from user_roles", Long.class)).isEqualTo(1);
        }
    }

    @Test
    void withoutIdentityOrSystemAccessNothingIsVisible() {
        closeFixtureAccess();

        for (String table : List.of("companies", "users", "user_roles", "employees", "work_shifts", "shift_swap_requests")) {
            assertThat(jdbcTemplate.queryForObject("select count(*) from " + table, Long.class)).as(table).isZero();
        }
        assertThat(employeeRepository.findAll()).isEmpty();
    }

    @Test
    void nativeWritesCannotReachAnotherTenant() {
        authenticateAs(tenantA, "OWNER");

        assertThat(jdbcTemplate.update("update work_shifts set notes = 'x' where id = ?", shiftB.getId())).isZero();
        assertThat(jdbcTemplate.update("delete from shift_swap_requests where id = ?", swapB.getId())).isZero();
        assertThatThrownBy(() -> jdbcTemplate.update(
                "insert into projects (id, active, company_id, name) values (?, true, ?, 'invasor')",
                UUID.randomUUID(), tenantB.company().getId()))
                .isInstanceOf(DataAccessException.class)
                .hasStackTraceContaining("row-level security");
        assertThatThrownBy(() -> jdbcTemplate.update(
                "update work_shifts set company_id = ? where id = ?", tenantB.company().getId(), shiftA.getId()))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void shiftsAndSwapsWithoutCompanyIdStayInsideTheTenant() {
        authenticateAs(tenantA, "OWNER");

        assertThat(workShiftRepository.findAll()).extracting(WorkShift::getId).containsExactly(shiftA.getId());
        assertThat(workShiftRepository.findById(shiftB.getId())).isEmpty();
        assertThat(swapRepository.findAll()).isEmpty();
        assertThat(swapRepository.findById(swapB.getId())).isEmpty();
    }

    @Test
    void hibernateFilterIsActiveInEachSessionIndependentlyOfRls() {
        var transaction = new TransactionTemplate(transactionManager);
        authenticateAs(tenantA, "OWNER");
        assertThat(transaction.<Boolean>execute(status ->
                entityManager.unwrap(Session.class).getEnabledFilter("tenantFilter") != null)).isTrue();

        authenticateAs(tenantA, "SYSTEM_ADMIN");
        assertThat(transaction.<Boolean>execute(status ->
                entityManager.unwrap(Session.class).getEnabledFilter("tenantFilter") != null)).isFalse();
        assertThat(jdbcTemplate.queryForObject("select count(*) from work_shifts", Long.class)).isEqualTo(2);
    }

    @Test
    void databaseRejectsLinksBetweenCompaniesEvenForTheOwner() {
        assertThatThrownBy(() -> ownerJdbc().update(
                "update work_shifts set employee_id = ? where id = ?", tenantA.employee().getId(), shiftB.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> ownerJdbc().update(
                "update shift_swap_requests set original_shift_id = ? where id = ?", shiftA.getId(), swapB.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> ownerJdbc().update(
                "update shift_swap_requests set requester_id = ? where id = ?", tenantA.employee().getId(), swapB.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> ownerJdbc().update(
                "update employees set company_id = ? where id = ?", tenantA.company().getId(), tenantB.employee().getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cyclePublicationsStayInsideTheTenant() {
        UUID publicationA = persistPublication(tenantA);
        UUID publicationB = persistPublication(tenantB);

        for (String statement : List.of(
                "update work_shifts set cycle_publication_id = ? where id = ?",
                "update work_shifts set cancelled_by_publication_id = ? where id = ?")) {
            assertRejectedForTheOwner(statement, publicationA, shiftB.getId());
        }
        assertRejectedForTheOwner("update work_shifts set schedule_cycle_id = "
                + "(select cycle_id from schedule_cycle_publications where id = ?) where id = ?", publicationA, shiftB.getId());
        assertRejectedForTheOwner(
                "update shift_swap_requests set compensation_shift_id = ? where id = ?", shiftA.getId(), swapB.getId());
        assertRejectedForTheOwner(
                "update shift_swap_requests set cancelled_by_publication_id = ? where id = ?", publicationA, swapB.getId());
        assertRejectedForTheOwner(
                "update schedule_cycle_publication_items set publication_id = ? where publication_id = ?",
                publicationA, publicationB);
        assertRejectedForTheOwner(
                "update schedule_cycle_publication_items set employee_id = ? where publication_id = ?",
                tenantA.employee().getId(), publicationB);

        authenticateAs(tenantA, "OWNER");
        for (String table : List.of("schedule_cycle_publications", "schedule_cycle_publication_items")) {
            assertThat(jdbcTemplate.queryForList("select company_id from " + table, UUID.class))
                    .as(table).containsExactly(tenantA.company().getId());
        }
    }

    @Test
    void runtimeRoleCannotChangeTheProtection() {
        for (String statement : List.of(
                "alter table work_shifts disable row level security",
                "drop policy tenant_isolation on work_shifts",
                "truncate table work_shifts cascade",
                "create table intruso (id int)",
                "select * from flyway_schema_history")) {
            assertThatThrownBy(() -> jdbcTemplate.execute(statement)).as(statement)
                    .isInstanceOf(DataAccessException.class);
        }
    }

    @Test
    void startupRefusesARoleThatSkipsRls() {
        assertThatCode(() -> new RuntimeDatabaseRoleVerifier(jdbcTemplate).afterPropertiesSet())
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> new RuntimeDatabaseRoleVerifier(ownerJdbc()).afterPropertiesSet())
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void systemAccessCannotStartInsideATransaction() {
        authenticateAs(tenantA, "OWNER");

        assertThatThrownBy(() -> new TransactionTemplate(transactionManager)
                .execute(status -> TenantAccessScope.callAsSystem(employeeRepository::findAll)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(TenantAccessScope.current().mode()).isEqualTo(TenantAccessScope.Mode.TENANT);
    }

    private static void assertRejectedForTheOwner(String statement, UUID... values) {
        assertThatThrownBy(() -> ownerJdbc().update(statement, (Object[]) values)).as(statement)
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static UUID persistPublication(TenantFixture tenant) {
        UUID company = tenant.company().getId();
        UUID cycle = UUID.randomUUID();
        UUID publication = UUID.randomUUID();
        ownerJdbc().update("""
                insert into schedule_cycles (id, public_id, company_id, year, month, timezone, status, business_version,
                    created_at, updated_at, version)
                values (?, gen_random_uuid(), ?, 2027, 1, 'America/Sao_Paulo', 'PUBLICADO', 1, now(), now(), 0)
                """, cycle, company);
        ownerJdbc().update("""
                insert into schedule_cycle_publications (id, company_id, cycle_id, business_version, status, effective_from,
                    published_at, published_by_id, created_shifts, cancelled_shifts, cancelled_swaps, kept_swaps)
                values (?, ?, ?, 1, 'CURRENT', current_date, now(), ?, 0, 0, 0, 0)
                """, publication, company, cycle, tenant.owner().getId());
        ownerJdbc().update("""
                insert into schedule_cycle_publication_items (id, company_id, publication_id, employee_id, assignment_date,
                    legend_code, legend_label, legend_impact, planned_minutes, modality)
                values (gen_random_uuid(), ?, ?, ?, current_date, 'T', 'Trabalho', 'WORKED', 480, 'PRESENCIAL')
                """, company, publication, tenant.employee().getId());
        return publication;
    }

    private WorkShift persistShift(Employee employee) {
        return workShiftRepository.saveAndFlush(WorkShift.builder()
                .employee(employee)
                .shiftDate(LocalDate.now().plusDays(10))
                .startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(17, 0))
                .build());
    }
}
