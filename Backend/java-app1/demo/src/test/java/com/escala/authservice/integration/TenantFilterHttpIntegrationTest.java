package com.escala.authservice.integration;

import com.escala.authservice.entity.Employee;
import com.escala.authservice.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CON-03: prova a defesa em profundidade sozinha. As rotas de sonda consultam o banco
 * sem informar companyId, como faria um service que esquecesse a checagem.
 */
@Import(TenantFilterHttpIntegrationTest.ProbeConfiguration.class)
@DisplayName("HTTP: consulta sem companyId nao cruza empresas")
class TenantFilterHttpIntegrationTest extends AbstractHttpIntegrationTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class ProbeConfiguration {
        @Bean
        ProbeController tenantProbeController(EmployeeRepository employees, PlatformTransactionManager transactions) {
            return new ProbeController(employees, new TransactionTemplate(transactions));
        }
    }

    @RestController
    static class ProbeController {
        private final EmployeeRepository employees;
        private final TransactionTemplate transaction;

        ProbeController(EmployeeRepository employees, TransactionTemplate transaction) {
            this.employees = employees;
            this.transaction = transaction;
        }

        @GetMapping("/test/tenant-probe/employees")
        List<UUID> all() {
            return employees.findAll().stream().map(Employee::getId).toList();
        }

        @GetMapping("/test/tenant-probe/employees-in-transaction")
        List<UUID> allInTransaction() {
            return transaction.execute(status -> all());
        }

        @GetMapping("/test/tenant-probe/employees/{id}")
        boolean visible(@PathVariable UUID id) {
            return employees.findById(id).isPresent();
        }
    }

    private TenantFixture tenantA;
    private TenantFixture tenantB;

    @BeforeEach
    void createTenants() {
        tenantA = persistTenantFixture("tenant-a");
        tenantB = persistTenantFixture("tenant-b");
    }

    @Test
    void listWithoutCompanyIdReturnsOnlyTheAuthenticatedTenant() {
        assertOnlyOwnEmployee("/test/tenant-probe/employees");
    }

    @Test
    void listInsideTransactionReturnsOnlyTheAuthenticatedTenant() {
        assertOnlyOwnEmployee("/test/tenant-probe/employees-in-transaction");
    }

    @Test
    void lookupByKnownForeignIdFindsNothing() {
        String token = login(tenantA.owner().getEmail(), "tenant-a");

        assertThat(get("/test/tenant-probe/employees/" + tenantA.employee().getId(), token).body()).isEqualTo("true");
        assertThat(get("/test/tenant-probe/employees/" + tenantB.employee().getId(), token).body()).isEqualTo("false");
    }

    @Test
    void systemAdminKeepsTheExplicitGlobalException() {
        persistUser(tenantA.company(), "root@tenant-a.test", "root", "SYSTEM_ADMIN");
        String token = login("root@tenant-a.test", "tenant-a");

        HttpResult result = get("/test/tenant-probe/employees", token);

        assertThat(result.status()).isEqualTo(200);
        assertThat(result.json().size()).isEqualTo(2);
    }

    @Test
    void profileEmailRemainsUniqueAcrossTenantsAfterIsolation() {
        String token = login(tenantA.owner().getEmail(), "tenant-a");

        HttpResult result = patch("/api/v1/users/me", token,
                Map.of("username", "owner-a", "email", tenantB.owner().getEmail()));

        assertThat(result.status()).isEqualTo(400);
        assertThat(userRepository.findById(tenantA.owner().getId()).orElseThrow().getEmail())
                .isEqualTo(tenantA.owner().getEmail());
    }

    @Test
    void profileAddressIsStoredAndUpdatedUnderIsolation() {
        String token = login(tenantA.owner().getEmail(), "tenant-a");
        for (String city : List.of("Santos", "Campinas")) {
            HttpResult result = patch("/api/v1/users/me", token,
                    Map.of("username", "owner-a", "email", tenantA.owner().getEmail(), "city", city));
            assertThat(result.status()).isEqualTo(200);
            assertThat(userRepository.findById(tenantA.owner().getId()).orElseThrow().getCity()).isEqualTo(city);
        }
    }

    private void assertOnlyOwnEmployee(String path) {
        // Alterna as empresas para provar que nada fica retido entre requisicoes.
        for (TenantFixture tenant : List.of(tenantA, tenantB, tenantA)) {
            HttpResult result = get(path, login(tenant.owner().getEmail(), tenant.company().getSlug()));

            assertThat(result.status()).isEqualTo(200);
            assertThat(result.json().valueStream().map(node -> UUID.fromString(node.asString())).toList())
                    .containsExactly(tenant.employee().getId());
        }
    }
}
