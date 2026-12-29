package com.escala.authservice.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers(disabledWithoutDocker = false)
class CapacityTriggerIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private final UUID company = UUID.randomUUID();
    private final UUID sector = UUID.randomUUID();
    private final UUID shift = UUID.randomUUID();
    private JdbcTemplate db;
    private TransactionTemplate transaction;

    @BeforeEach
    void prepare() {
        var source = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        Flyway.configure().dataSource(source)
                .placeholders(Map.of("runtime_role", POSTGRES.getUsername())).load().migrate();
        db = new JdbcTemplate(source);
        transaction = new TransactionTemplate(new JdbcTransactionManager(source));
        db.update("insert into companies (id,active,name,slug) values (?,true,'Fixture',?)",
                company, company.toString());
        db.update("insert into sectors (id,company_id,name) values (?,?,'Fixture')", sector, company);
    }

    private UUID employee(UUID sectorId) {
        UUID id = UUID.randomUUID();
        db.update("""
                insert into employees (id,public_id,company_id,sector_id,active,email,full_name)
                values (?,gen_random_uuid(),?,?,true,?,'Fixture')
                """, id, company, sectorId, id + "@example.invalid");
        return id;
    }

    private void schedule(UUID id, String status) {
        db.update("""
                insert into work_shifts (id,employee_id,company_id,shift_date,start_time,end_time,version,status,work_mode)
                values (?,?,?,'2026-12-28','08:00','17:00',0,?,'PRESENCIAL')
                """, id, employee(sector), company, status);
    }

    private void rule(boolean active, int minimum) {
        db.update("""
                insert into operational_capacities
                (id,active,day_of_week,start_time,end_time,min_employees_required,company_id,target_id,target_type)
                values (gen_random_uuid(),?,1,'08:00','17:00',?,?,?,'SECTOR')
                """, active, minimum, company, sector);
    }

    private void blocked(String statement, Object... args) {
        assertThatThrownBy(() -> db.update(statement, args))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("Capacidade minima");
    }

    @Test
    void editAndSameSectorReplacementKeepCoverageAtMinimum() {
        schedule(shift, "SCHEDULED");
        rule(true, 1);
        assertThat(db.update("update work_shifts set notes='edit' where id=?", shift)).isOne();
        assertThat(db.update("update work_shifts set employee_id=? where id=?", employee(sector), shift)).isOne();
    }

    @Test
    void movingChecksSourceAndCancellationCannotRemoveLastCoverage() {
        schedule(shift, "SCHEDULED");
        rule(true, 1);
        UUID other = UUID.randomUUID();
        db.update("insert into sectors (id,company_id,name) values (?,?,'Other')", other, company);
        blocked("update work_shifts set employee_id=? where id=?", employee(other), shift);
        blocked("update work_shifts set shift_date=shift_date+1 where id=?", shift);
        blocked("update work_shifts set end_time='18:00' where id=?", shift);
        blocked("update work_shifts set status='CANCELLED' where id=?", shift);
        schedule(UUID.randomUUID(), "SCHEDULED");
        assertThat(db.update("update work_shifts set status='CANCELLED' where id=?", shift)).isOne();
    }

    @Test
    void retiredRuleCannotBlockDeletion() {
        schedule(shift, "SCHEDULED");
        rule(false, 2);
        assertThat(db.update("delete from work_shifts where id=?", shift)).isOne();
    }

    @Test
    void everyActiveMinimumAppliesIndependentlyOfRetiredRules() {
        schedule(shift, "SCHEDULED");
        schedule(UUID.randomUUID(), "SCHEDULED");
        rule(false, 5);
        rule(true, 1);
        rule(true, 2);
        blocked("delete from work_shifts where id=?", shift);
        schedule(UUID.randomUUID(), "SCHEDULED");
        assertThat(db.update("delete from work_shifts where id=?", shift)).isOne();
    }

    @ParameterizedTest
    @ValueSource(strings = {"CANCELLED", "WORKED", "ABSENT"})
    void nonScheduledRowsDoNotReduceCoverage(String status) {
        schedule(shift, status);
        rule(true, 2);
        assertThat(db.update("update work_shifts set notes='edit' where id=?", shift)).isOne();
        assertThat(db.update("delete from work_shifts where id=?", shift)).isOne();
    }

    @Test
    void unrelatedWindowAndCompanyDoNotContributeOrBlock() {
        schedule(shift, "SCHEDULED");
        UUID late = UUID.randomUUID();
        schedule(late, "SCHEDULED");
        db.update("update work_shifts set start_time='18:00', end_time='21:00' where id=?", late);
        rule(true, 1);
        blocked("delete from work_shifts where id=?", shift);
        UUID other = UUID.randomUUID();
        db.update("insert into companies (id,active,name,slug) values (?,true,'Other',?)",
                other, other.toString());
        db.update("update operational_capacities set company_id=? where company_id=?", other, company);
        assertThat(db.update("delete from work_shifts where id=?", shift)).isOne();
    }

    @Test
    void existingDeficitDoesNotPreventEditsOrRestoringCoverage() {
        schedule(shift, "CANCELLED");
        rule(true, 3);
        assertThat(db.update("update work_shifts set status='SCHEDULED' where id=?", shift)).isOne();
        assertThat(db.update("update work_shifts set notes='edit' where id=?", shift)).isOne();
    }

    @Test
    void replacementCanRestoreCoverageBeforeCommit() {
        schedule(shift, "SCHEDULED");
        rule(true, 1);
        transaction.executeWithoutResult(status -> {
            db.update("delete from work_shifts where id=?", shift);
            schedule(UUID.randomUUID(), "WORKED");
        });
        assertThat(db.queryForObject("select count(*) from work_shifts where id=?", Integer.class, shift)).isZero();
    }

    @Test
    void finalWindowWinsOverIntermediateEdit() {
        schedule(shift, "SCHEDULED");
        rule(true, 1);
        transaction.executeWithoutResult(status -> {
            db.update("update work_shifts set end_time='18:00' where id=?", shift);
            db.update("update work_shifts set end_time='17:00' where id=?", shift);
        });
        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            db.update("update work_shifts set notes='edit' where id=?", shift);
            db.update("update work_shifts set end_time='18:00' where id=?", shift);
        })).isInstanceOf(DataAccessException.class).hasMessageContaining("Capacidade minima");
        assertThat(db.queryForObject("select end_time='17:00' from work_shifts where id=?", Boolean.class, shift))
                .isTrue();
    }

    @Test
    void overlappingWindowsHaveIndependentMinimums() {
        schedule(shift, "SCHEDULED");
        rule(true, 1);
        db.update("""
                insert into operational_capacities
                (id,active,day_of_week,start_time,end_time,min_employees_required,company_id,target_id,target_type)
                values (gen_random_uuid(),true,1,'07:00','19:00',1,?,?,'SECTOR')
                """, company, sector);
        blocked("update work_shifts set start_time='07:30' where id=?", shift);
    }
}
