package com.escala.authservice.config;

import com.escala.authservice.entity.Company;
import com.escala.authservice.entity.Employee;
import com.escala.authservice.entity.Role;
import com.escala.authservice.entity.User;
import com.escala.authservice.repository.CompanyRepository;
import com.escala.authservice.repository.EmployeeRepository;
import com.escala.authservice.repository.RoleRepository;
import com.escala.authservice.repository.UserRepository;
import com.escala.authservice.security.TenantAccessScope;
import com.escala.authservice.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
@Conditional(DataInitializer.DevelopmentOnly.class)
@ConditionalOnProperty(prefix = "application.seed", name = "enabled", havingValue = "true", matchIfMissing = false)
public class DataInitializer {
    private final RoleRepository roleRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    // @Profile alone also accepts mixed profiles and a default development profile.
    static boolean developmentOnly(Environment environment) {
        String[] profiles = environment.getActiveProfiles();
        return profiles.length == 1 && "development".equals(profiles[0]);
    }

    static final class DevelopmentOnly implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            return developmentOnly(context.getEnvironment());
        }
    }

    record DemoAccount(String username, String alias, String role) {
        String email() {
            return alias + "@escala.local";
        }
    }

    static final List<DemoAccount> ACCOUNTS = List.of(
            new DemoAccount("admin", "admin", "ADMIN"),
            new DemoAccount("funcionario", "funcionario", "USER"),
            new DemoAccount("Diretor", "dir", "MANAGER_DIRETOR"),
            new DemoAccount("Gerente", "ger", "MANAGER_GERENTE"),
            new DemoAccount("Coordenador", "coord", "MANAGER_COORDENADOR"),
            new DemoAccount("Supervisor", "sup", "MANAGER_SUPERVISOR"));

    @Bean
    CommandLineRunner seedDevelopmentData(TransactionTemplate transaction, Environment environment) {
        return args -> {
            // Scope must precede transaction creation and connection checkout.
            try (var ignored = TenantAccessScope.openSystemAccess()) {
                transaction.executeWithoutResult(status -> seed(environment));
            }
        };
    }

    private void seed(Environment environment) {
        // Never add privileged accounts to an existing tenant or reset existing users.
        if (companyRepository.findBySlug(CompanyService.DEFAULT_COMPANY_SLUG).isPresent()) {
            return;
        }
        Company company = companyRepository.save(Company.builder()
                .name("Escala Demo").slug(CompanyService.DEFAULT_COMPANY_SLUG)
                .theme("system").active(true).build());

        for (DemoAccount account : ACCOUNTS) {
            Role role = roleRepository.findByName(account.role()).orElseThrow();
            User user = userRepository.save(User.builder()
                    .username(account.username()).email(account.email())
                    .password(encodeLocalPassword(environment, account))
                    .roles(Set.of(role)).theme("system").active(true).company(company).build());
            if ("USER".equals(account.role())) {
                employeeRepository.save(Employee.builder()
                        .fullName("Funcionario Demo").email(account.email())
                        .active(true).user(user).company(company).build());
            }
        }
    }

    private String encodeLocalPassword(Environment environment, DemoAccount account) {
        String configured = environment.getProperty("application.seed.passwords." + account.alias());
        if (configured == null || configured.isBlank()) {
            return passwordEncoder.encode(UUID.randomUUID().toString());
        }
        if (configured.length() < 8 || configured.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Senha local de demonstracao fora dos limites do BCrypt");
        }
        return passwordEncoder.encode(configured);
    }
}
