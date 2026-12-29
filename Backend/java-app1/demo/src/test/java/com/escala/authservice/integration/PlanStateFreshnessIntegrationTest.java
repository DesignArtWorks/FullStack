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
import static org.assertj.core.api.Assertions.assertThatCode;

@DisplayName("Plano: decisoes usam o estado commitado por outras transacoes")
class PlanStateFreshnessIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private PlatformTransactionManager transactionManager;

    /**
     * Executa em outra thread, fora da transacao do teste, para commitar de imediato. Usa a conexao do dono
     * porque a nova thread nao tem escopo de empresa e o RLS esconderia a linha.
     */
    private void commitConcurrently(String sql, Object id) {
        assertThat(CompletableFuture.supplyAsync(() -> ownerJdbc().update(sql, id)).join()).isEqualTo(1);
    }

    @Test
    @DisplayName("travar a empresa atualiza o plano ja carregado na transacao")
    void lockRefreshesLoadedCompany() {
        Company company = persistCompany("empresa-a");
        company.setCity("Recife");
        companyRepository.saveAndFlush(company);

        String planAfterLock = new TransactionTemplate(transactionManager).execute(status -> {
            Company loaded = companyRepository.findById(company.getId()).orElseThrow();
            commitConcurrently("update companies set plan_type = 'ESSENTIAL' where id = ?", company.getId());
            companyRepository.lockById(company.getId());
            return loaded.getPlanType();
        });

        assertThat(planAfterLock).isEqualTo("ESSENTIAL");
    }

    @Test
    @DisplayName("travar a empresa nao trava o endereco, que a edicao cadastral grava antes da empresa")
    void lockDoesNotReachAddress() {
        Company company = persistCompany("empresa-a");
        company.setCity("Recife");
        companyRepository.saveAndFlush(company);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            companyRepository.lockById(company.getId());

            assertThatCode(() -> commitConcurrently("""
                    with livre as (select id from addresses where id = (select address_id from companies where id = ?) for update nowait)
                    update addresses set city = 'Olinda' where id in (select id from livre)
                    """, company.getId())).doesNotThrowAnyException();
        });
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
