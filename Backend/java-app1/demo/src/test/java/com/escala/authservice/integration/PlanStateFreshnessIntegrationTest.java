package com.escala.authservice.integration;

import com.escala.authservice.entity.Company;
import com.escala.authservice.entity.Employee;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Plano: decisoes usam o estado commitado por outras transacoes")
class PlanStateFreshnessIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private PlatformTransactionManager transactionManager;

    /** Executa em outra thread, fora da transacao do teste, para commitar de imediato. */
    private void commitConcurrently(String sql, Object id) {
        CompletableFuture.runAsync(() -> jdbcTemplate.update(sql, id)).join();
    }

    @Test
    @DisplayName("travar a empresa atualiza o plano ja carregado na transacao")
    void lockRefreshesLoadedCompany() {
        Company company = persistCompany("empresa-a");

        String planAfterLock = new TransactionTemplate(transactionManager).execute(status -> {
            Company loaded = companyRepository.findById(company.getId()).orElseThrow();
            commitConcurrently("update companies set plan_type = 'ESSENTIAL' where id = ?", company.getId());
            companyRepository.lockById(company.getId());
            return loaded.getPlanType();
        });

        assertThat(planAfterLock).isEqualTo("ESSENTIAL");
    }

    @Test
    @DisplayName("editar funcionario nao desfaz uma inativacao concorrente")
    void editingDoesNotUndoConcurrentDeactivation() {
        Employee employee = persistEmployee(persistCompany("empresa-a"), null, "colab@empresa-a.test", "Colab");

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Employee loaded = employeeRepository.findById(employee.getId()).orElseThrow();
            commitConcurrently("update employees set active = false where id = ?", employee.getId());
            loaded.setFullName("Nome novo");
            loaded.setActive(true);
            employeeRepository.save(loaded);
        });

        Employee saved = employeeRepository.findById(employee.getId()).orElseThrow();
        assertThat(saved.getFullName()).isEqualTo("Nome novo");
        assertThat(saved.isActive()).isFalse();
    }
}
