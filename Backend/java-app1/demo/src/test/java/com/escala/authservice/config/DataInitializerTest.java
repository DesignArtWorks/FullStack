package com.escala.authservice.config;

import com.escala.authservice.repository.CompanyRepository;
import com.escala.authservice.repository.EmployeeRepository;
import com.escala.authservice.repository.RoleRepository;
import com.escala.authservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DataInitializerTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(DataInitializer.class)
            .withBean(CompanyRepository.class, () -> mock(CompanyRepository.class))
            .withBean(EmployeeRepository.class, () -> mock(EmployeeRepository.class))
            .withBean(RoleRepository.class, () -> mock(RoleRepository.class))
            .withBean(UserRepository.class, () -> mock(UserRepository.class))
            .withBean(TransactionTemplate.class, () -> mock(TransactionTemplate.class))
            .withBean(PasswordEncoder.class, () -> mock(PasswordEncoder.class));

    @Test
    void disabledUnlessExplicitlyRequested() {
        context.withPropertyValues("spring.profiles.active=development")
                .run(ctx -> assertThat(ctx).doesNotHaveBean("seedDevelopmentData"));
        context.withPropertyValues("spring.profiles.active=development", "application.seed.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean("seedDevelopmentData"));
    }

    @Test
    void optInCannotOverrideNonLocalOrMixedProfiles() {
        var enabled = context.withPropertyValues("application.seed.enabled=true");
        enabled.withPropertyValues("spring.profiles.default=development")
                .run(ctx -> assertThat(ctx).doesNotHaveBean("seedDevelopmentData"));
        for (String profiles : new String[]{"homolog", "production", "test", "unknown",
                "development,production", "homolog,development", "development,test"}) {
            enabled.withPropertyValues("spring.profiles.active=" + profiles)
                    .run(ctx -> assertThat(ctx).doesNotHaveBean("seedDevelopmentData"));
        }
        enabled.withPropertyValues("spring.profiles.active=development")
                .run(ctx -> assertThat(ctx).hasBean("seedDevelopmentData"));
    }
}
