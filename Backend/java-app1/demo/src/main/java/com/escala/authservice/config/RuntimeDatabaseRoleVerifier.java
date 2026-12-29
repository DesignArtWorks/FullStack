package com.escala.authservice.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Refuses to start when the runtime database role would silently skip Row Level Security:
 * superusers, BYPASSRLS roles and table owners are not subject to it.
 */
@Component
@RequiredArgsConstructor
public class RuntimeDatabaseRoleVerifier implements InitializingBean {

    private static final String ROLE_SKIPS_RLS = """
            select r.rolsuper or r.rolbypassrls or exists (
                select 1 from pg_class c
                where c.relnamespace = 'public'::regnamespace and c.relkind in ('r', 'p')
                  and pg_has_role(r.oid, c.relowner, 'member'))
            from pg_roles r where r.rolname = current_user
            """;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void afterPropertiesSet() {
        if (!Boolean.FALSE.equals(jdbcTemplate.queryForObject(ROLE_SKIPS_RLS, Boolean.class))) {
            throw new IllegalStateException("DB_USER ignora o isolamento entre empresas (dono das tabelas, superusuario "
                    + "ou BYPASSRLS). Use um usuario exclusivo de execucao; veja docs/adr-010-rls-isolamento-tenant.md");
        }
    }
}
