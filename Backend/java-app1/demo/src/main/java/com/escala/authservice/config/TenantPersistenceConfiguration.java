package com.escala.authservice.config;

import com.escala.authservice.security.TenantAccessScope;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.AbstractEntityManagerFactoryBean;

import javax.sql.DataSource;

/** Applies the tenant scope to every Hibernate session and every pooled connection. */
@Configuration(proxyBeanMethods = false)
public class TenantPersistenceConfiguration {

    static final String HIBERNATE_FILTER_NAME = "tenantFilter";
    static final String TENANT_PARAMETER_NAME = "tenantId";

    @Bean
    static BeanPostProcessor tenantPersistencePostProcessor() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessBeforeInitialization(Object bean, String beanName) {
                if (bean instanceof AbstractEntityManagerFactoryBean factory) {
                    factory.setEntityManagerInitializer(TenantPersistenceConfiguration::enableTenantFilter);
                }
                return bean;
            }

            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                return bean instanceof DataSource dataSource && !(bean instanceof TenantAwareDataSource)
                        ? new TenantAwareDataSource(dataSource)
                        : bean;
            }
        };
    }

    /**
     * Runs for each session Spring opens. Enabling the filter from a servlet filter has no effect:
     * with open-in-view disabled there is no session bound to the request at that point.
     */
    private static void enableTenantFilter(EntityManager entityManager) {
        TenantAccessScope scope = TenantAccessScope.current();
        if (scope.mode() == TenantAccessScope.Mode.TENANT) {
            entityManager.unwrap(Session.class)
                    .enableFilter(HIBERNATE_FILTER_NAME)
                    .setParameter(TENANT_PARAMETER_NAME, scope.tenantId());
        }
    }
}
