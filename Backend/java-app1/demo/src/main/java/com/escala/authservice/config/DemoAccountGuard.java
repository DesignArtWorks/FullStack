package com.escala.authservice.config;

import com.escala.authservice.security.TenantAccessScope;
import com.escala.authservice.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DemoAccountGuard implements SmartInitializingSingleton {
    private final Environment environment;
    private final JdbcTemplate jdbc;

    @Override
    public void afterSingletonsInstantiated() {
        if (DataInitializer.developmentOnly(environment)) {
            return;
        }
        // Startup has no principal. Without explicit scope RLS hides the reserved accounts.
        try (var ignored = TenantAccessScope.openSystemAccess()) {
            checkReservedAccounts();
        }
    }

    private void checkReservedAccounts() {
        // Check only the reserved tenant and identities, without reading password hashes.
        for (var account : DataInitializer.ACCOUNTS) {
            Boolean found = jdbc.queryForObject("""
                    select exists (select 1 from users u join companies c on c.id = u.company_id
                      where c.slug = ? and lower(u.email) = ?)
                    """, Boolean.class, CompanyService.DEFAULT_COMPANY_SLUG, account.email());
            if (Boolean.TRUE.equals(found)) {
                throw new IllegalStateException("DEMO_ACCOUNT_PRESENT: revise a base antes de iniciar");
            }
        }
    }
}
