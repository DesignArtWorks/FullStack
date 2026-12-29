package com.escala.authservice.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers(disabledWithoutDocker = false)
class StructuralSeedMigrationIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void upgradePreservesExistingDataAndEnforcesCapacityWithoutDemoUsers() {
        var source = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        Flyway.configure().dataSource(source)
                .placeholders(Map.of("runtime_role", POSTGRES.getUsername())).target("2026102905").load().migrate();
        var db = new JdbcTemplate(source);
        UUID role = UUID.randomUUID();
        UUID company = UUID.randomUUID();
        UUID sector = UUID.randomUUID();
        UUID employee = UUID.randomUUID();
        db.update("insert into roles (id,name) values (?, 'ADMIN')", role);
        db.update("insert into companies (id,active,name,slug) values (?,true,'Fixture','fixture')", company);
        db.update("insert into sectors (id,company_id,name) values (?,?,'Fixture')", sector, company);
        db.update("""
                insert into employees (id,public_id,company_id,sector_id,active,email,full_name)
                values (?,gen_random_uuid(),?,?,true,'fixture@example.invalid','Fixture')
                """, employee, company, sector);
        db.update("""
                insert into work_shifts (id,employee_id,shift_date,start_time,end_time,version,status,work_mode)
                values (gen_random_uuid(),?,'2026-12-28','08:00','17:00',0,'SCHEDULED','PRESENCIAL')
                """, employee);
        db.update("""
                insert into operational_capacities
                (id,active,day_of_week,start_time,end_time,min_employees_required,company_id,target_id,target_type)
                values (gen_random_uuid(),true,1,'08:00','17:00',1,?,?,'SECTOR')
                """, company, sector);

        // Reproduce the develop migration order, including the deferred trigger from #199.
        Flyway.configure().dataSource(source)
                .placeholders(Map.of("runtime_role", POSTGRES.getUsername())).target("2026122851").load().migrate();
        assertThat(db.queryForObject("select count(*) from roles", Integer.class)).isOne();
        Flyway flyway = Flyway.configure().dataSource(source)
                .placeholders(Map.of("runtime_role", POSTGRES.getUsername())).target("2026122852").load();
        assertThat(flyway.migrate().migrationsExecuted).isOne();
        assertThat(db.queryForObject("""
                select count(*) from pg_trigger
                where tgrelid='work_shifts'::regclass and tgname='trg_check_operational_capacity'
                  and tgdeferrable and tginitdeferred
                """, Integer.class)).isOne();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        Flyway upgrade = Flyway.configure().dataSource(source)
                .placeholders(Map.of("runtime_role", POSTGRES.getUsername())).load();
        upgrade.migrate();
        assertThat(upgrade.migrate().migrationsExecuted).isZero();
        assertThat(db.queryForObject("select company_id from work_shifts", UUID.class)).isEqualTo(company);
        assertThat(db.queryForObject("select id from roles where name='ADMIN'", UUID.class)).isEqualTo(role);
        assertThat(db.queryForObject("select count(*) from roles", Integer.class)).isEqualTo(10);
        assertThat(db.queryForObject("select id from companies", UUID.class)).isEqualTo(company);
        assertThat(db.queryForObject("select count(*) from users", Integer.class)).isZero();
        assertThat(db.queryForObject("select count(*) from user_roles", Integer.class)).isZero();
        assertThatThrownBy(() -> db.update("delete from work_shifts where employee_id=?", employee))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("Capacidade minima");
        assertThat(db.queryForObject("select count(*) from work_shifts", Integer.class)).isOne();
    }
}
