package com.escala.authservice.integration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers(disabledWithoutDocker = false)
@DisplayName("Migracao: empresa em turnos, trocas e ausencias existentes")
class TenantCompanyMigrationIntegrationTest {

    private static final String BEFORE = "2026102905";
    private static final String COMPANY_A = "10000000-0000-0000-0000-00000000000a";
    private static final String COMPANY_B = "10000000-0000-0000-0000-00000000000b";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private JdbcTemplate db;

    @BeforeEach
    void legacyDatabase() {
        db = new JdbcTemplate(new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
        db.execute("drop schema public cascade; create schema public");
        flyway().target(BEFORE).load().migrate();
        for (String key : new String[]{"a", "b"}) {
            db.execute("""
                    insert into companies (id, active, name, slug) values ('10000000-0000-0000-0000-00000000000%1$s', true, '%1$s', '%1$s');
                    insert into employees (id, public_id, active, company_id, email, full_name)
                    values ('20000000-0000-0000-0000-00000000000%1$s', gen_random_uuid(), true,
                            '10000000-0000-0000-0000-00000000000%1$s', '%1$s@example.test', '%1$s');
                    insert into work_shifts (id, employee_id, shift_date, start_time, end_time, version, work_mode, status)
                    values ('30000000-0000-0000-0000-00000000000%1$s', '20000000-0000-0000-0000-00000000000%1$s',
                            '2027-01-10', '08:00', '17:00', 0, 'PRESENCIAL', 'SCHEDULED');
                    insert into absences (id, employee_id, absence_date)
                    values (gen_random_uuid(), '20000000-0000-0000-0000-00000000000%1$s', '2027-01-11');
                    """.formatted(key));
        }
    }

    @Test
    void fillsTheCompanyWithoutFiringOperationalTriggers() {
        swap("a", "a");
        db.execute("""
                create function legacy_block() returns trigger language plpgsql as $$ begin raise exception 'bloqueado'; end $$;
                create trigger legacy_block before update on work_shifts for each row execute function legacy_block();
                """);

        flyway().load().migrate();

        assertThat(db.queryForList("select company_id::text from work_shifts order by id", String.class))
                .containsExactly(COMPANY_A, COMPANY_B);
        assertThat(db.queryForList("select company_id::text from absences order by company_id", String.class))
                .containsExactly(COMPANY_A, COMPANY_B);
        assertThat(db.queryForObject("select company_id::text from shift_swap_requests", String.class)).isEqualTo(COMPANY_A);
        assertThat(db.queryForObject("select tgenabled::text from pg_trigger where tgname = 'legacy_block'", String.class))
                .isEqualTo("O");
    }

    @Test
    void stopsAndKeepsDataWhenTheCompanyIsAmbiguous() {
        swap("a", "b");

        assertThatThrownBy(() -> flyway().load().migrate()).hasMessageContaining("Empresa ambigua");

        assertThat(db.queryForObject("select count(*) from shift_swap_requests", Long.class)).isEqualTo(1);
        assertThat(db.queryForObject("""
                select count(*) from information_schema.columns
                where table_name = 'work_shifts' and column_name = 'company_id'
                """, Long.class)).isZero();
    }

    private void swap(String shift, String requester) {
        db.update("insert into shift_swap_requests (id, original_shift_id, requester_id, status) values (gen_random_uuid(), "
                + "'30000000-0000-0000-0000-00000000000" + shift + "', '20000000-0000-0000-0000-00000000000" + requester
                + "', 'PENDING')");
    }

    private FluentConfiguration flyway() {
        return Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .placeholders(Map.of("runtime_role", POSTGRES.getUsername()));
    }
}
