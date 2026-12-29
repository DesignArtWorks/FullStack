package com.escala.authservice.integration;

import com.escala.authservice.entity.AiUsage;
import com.escala.authservice.entity.Company;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.User;
import com.escala.authservice.repository.AiUsageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("HTTP plano e trial: regras comerciais aplicadas no backend")
class PlanEnforcementHttpIntegrationTest extends AbstractHttpIntegrationTest {

    /** Limite de funcionarios ativos do plano FREE. */
    private static final int FREE_LIMIT = 5;

    @Autowired
    private AiUsageRepository aiUsageRepository;

    private Company company;
    private Employee firstEmployee;
    private String ownerToken;

    @BeforeEach
    void seed() {
        TenantFixture fixture = persistTenantFixture("empresa-a");
        company = fixture.company();
        firstEmployee = fixture.employee();
        ownerToken = login("owner@empresa-a.test", "empresa-a");
    }

    private HttpResult put(String path, String token, Object body) {
        return send("PUT", path, token, body, null);
    }

    private Company reload(Company target) {
        return companyRepository.findById(target.getId()).orElseThrow();
    }

    @Nested
    @DisplayName("PUT /api/v1/companies/{id}: plano e trial")
    class CommercialTerms {

        private Map<String, Object> companyBody(String name) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("name", name);
            return body;
        }

        @Test
        @DisplayName("OWNER nao muda o plano da propria empresa")
        void ownerCannotChangePlan() {
            Map<String, Object> body = companyBody("Nome novo");
            body.put("planType", "CRITICAL");

            HttpResult result = put("/api/v1/companies/" + company.getId(), ownerToken, body);

            assertThat(result.status()).isEqualTo(403);
            assertThat(reload(company).getPlanType()).isEqualTo("FREE");
            assertThat(reload(company).getName()).isEqualTo("Empresa empresa-a");
        }

        @Test
        @DisplayName("OWNER nao estende o trial da propria empresa")
        void ownerCannotExtendTrial() {
            OffsetDateTime expired = OffsetDateTime.now().minusDays(1).truncatedTo(ChronoUnit.SECONDS);
            company.setPlanType("TRIAL");
            company.setTrialExpiresAt(expired);
            companyRepository.saveAndFlush(company);
            Map<String, Object> body = companyBody("Nome novo");
            body.put("trialExpiresAt", OffsetDateTime.now().plusYears(1).toString());

            HttpResult result = put("/api/v1/companies/" + company.getId(), ownerToken, body);

            assertThat(result.status()).isEqualTo(403);
            assertThat(reload(company).getTrialExpiresAt().toInstant()).isEqualTo(expired.toInstant());
        }

        @Test
        @DisplayName("OWNER continua editando os dados cadastrais")
        void ownerStillUpdatesRegistrationData() {
            HttpResult result = put("/api/v1/companies/" + company.getId(), ownerToken, companyBody("Nome novo"));

            assertThat(result.status()).isEqualTo(200);
            assertThat(reload(company).getName()).isEqualTo("Nome novo");
            assertThat(reload(company).getPlanType()).isEqualTo("FREE");
        }

        @Test
        @DisplayName("SYSTEM_ADMIN continua podendo ajustar o plano")
        void systemAdminStillChangesPlan() {
            persistUser(persistCompany("plataforma"), "root@plataforma.test", "root", "SYSTEM_ADMIN");
            Map<String, Object> body = companyBody("Empresa empresa-a");
            body.put("planType", "PROFESSIONAL");

            HttpResult result = put("/api/v1/companies/" + company.getId(),
                    login("root@plataforma.test", "plataforma"), body);

            assertThat(result.status()).isEqualTo(200);
            assertThat(reload(company).getPlanType()).isEqualTo("PROFESSIONAL");
        }
    }

    @Nested
    @DisplayName("IA com trial")
    class AiDuringTrial {

        private HttpResult askAi(OffsetDateTime trialExpiresAt) {
            company.setPlanType("TRIAL");
            company.setTrialExpiresAt(trialExpiresAt);
            companyRepository.saveAndFlush(company);
            return post("/api/v1/ai/suggest-replacement", ownerToken, Map.of("date", "2026-12-01"));
        }

        @Test
        @DisplayName("trial vencido bloqueia a IA e nao consome credito")
        void expiredTrialBlocksAi() {
            HttpResult result = askAi(OffsetDateTime.now().minusMinutes(1));

            assertThat(result.status()).isEqualTo(409);
            assertThat(aiUsageRepository.count()).isZero();
        }

        @Test
        @DisplayName("uso desde a meia-noite do dia 1 conta no limite mensal de creditos")
        void usageFromStartOfMonthCounts() {
            OffsetDateTime startOfMonth = OffsetDateTime.now().withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS);
            User owner = userRepository.findByEmailAndCompanyId("owner@empresa-a.test", company.getId()).orElseThrow();
            // TRIAL permite 20 creditos/mes.
            for (int i = 0; i < 20; i++) {
                aiUsageRepository.saveAndFlush(AiUsage.builder()
                        .user(owner).company(company).feature("SEED").usedAt(startOfMonth)
                        .creditsConsumed(1).promptRef("seed").build());
            }

            assertThat(askAi(OffsetDateTime.now().plusDays(1)).status()).isEqualTo(409);
            assertThat(aiUsageRepository.count()).isEqualTo(20);
        }

        @Test
        @DisplayName("uso do mes anterior nao conta no limite mensal de creditos")
        void usageFromPreviousMonthDoesNotCount() {
            OffsetDateTime previousMonth = OffsetDateTime.now().withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS).minusSeconds(1);
            User owner = userRepository.findByEmailAndCompanyId("owner@empresa-a.test", company.getId()).orElseThrow();
            for (int i = 0; i < 20; i++) {
                aiUsageRepository.saveAndFlush(AiUsage.builder()
                        .user(owner).company(company).feature("SEED").usedAt(previousMonth)
                        .creditsConsumed(1).promptRef("seed").build());
            }

            assertThat(askAi(OffsetDateTime.now().plusDays(1)).status()).isEqualTo(200);
        }

        @Test
        @DisplayName("trial vigente segue com a IA liberada")
        void activeTrialKeepsAi() {
            assertThat(askAi(OffsetDateTime.now().plusDays(1)).status()).isEqualTo(200);
            assertThat(aiUsageRepository.count()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("reativacao de funcionario")
    class Reactivation {

        private Employee employee(Company owner, String key, boolean active) {
            return employeeRepository.saveAndFlush(Employee.builder()
                    .fullName(key).email(key + "@" + owner.getSlug() + ".test").active(active).company(owner).build());
        }

        private void fillUpTo(Company owner, int activeCount) {
            long current = employeeRepository.countByActiveTrueAndCompanyId(owner.getId());
            for (long i = current; i < activeCount; i++) {
                employee(owner, "seed" + i, true);
            }
        }

        private HttpResult save(Employee target, boolean active) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("fullName", target.getFullName());
            body.put("email", target.getEmail());
            body.put("active", active);
            return put("/api/v1/employees/" + target.getId(), ownerToken, body);
        }

        private long activeCount() {
            return employeeRepository.countByActiveTrueAndCompanyId(company.getId());
        }

        @Test
        @DisplayName("reativar acima do limite do plano e rejeitado")
        void reactivationRespectsPlanLimit() {
            fillUpTo(company, FREE_LIMIT);
            Employee inactive = employee(company, "inativo", false);

            assertThat(save(inactive, true).status()).isEqualTo(409);
            assertThat(activeCount()).isEqualTo(FREE_LIMIT);
        }

        @Test
        @DisplayName("reativar com vaga no plano funciona, sem contar funcionarios de outra empresa")
        void reactivationWithFreeSlotIgnoresOtherTenants() {
            Company other = persistCompany("empresa-b");
            fillUpTo(other, FREE_LIMIT);
            Employee inactive = employee(company, "inativo", false);

            assertThat(save(inactive, true).status()).isEqualTo(200);
            assertThat(activeCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("editar funcionario ja ativo no limite do plano continua permitido")
        void editingActiveEmployeeAtLimitIsAllowed() {
            fillUpTo(company, FREE_LIMIT);

            assertThat(save(firstEmployee, true).status()).isEqualTo(200);
            assertThat(activeCount()).isEqualTo(FREE_LIMIT);
        }
    }
}
