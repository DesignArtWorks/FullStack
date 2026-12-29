package com.escala.authservice.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Which rows the current thread may reach in the database (CON-03).
 *
 * <p>The scope feeds both the Hibernate filter and PostgreSQL Row Level Security. It comes from the
 * authenticated principal. Flows that run before a tenant exists (login, payment webhook, startup)
 * must open system access explicitly; anything else without an identity reaches no tenant row.</p>
 */
public record TenantAccessScope(Mode mode, UUID tenantId) {

    public enum Mode { NONE, TENANT, GLOBAL }

    private static final TenantAccessScope NONE = new TenantAccessScope(Mode.NONE, null);
    private static final TenantAccessScope GLOBAL = new TenantAccessScope(Mode.GLOBAL, null);
    private static final ThreadLocal<Integer> SYSTEM_DEPTH = new ThreadLocal<>();

    public static TenantAccessScope current() {
        if (SYSTEM_DEPTH.get() != null) {
            return GLOBAL;
        }
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
            return NONE;
        }
        if (principal.roles() != null && principal.roles().contains("SYSTEM_ADMIN")) {
            return GLOBAL;
        }
        return principal.companyId() == null ? NONE : new TenantAccessScope(Mode.TENANT, principal.companyId());
    }

    /**
     * Opens cross-tenant access until the handle is closed. The scope is applied when a connection
     * is borrowed, so it cannot start inside a transaction that already holds one.
     */
    public static SystemAccess openSystemAccess() {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Acesso de sistema deve ser aberto antes da transacao");
        }
        SYSTEM_DEPTH.set(SYSTEM_DEPTH.get() == null ? 1 : SYSTEM_DEPTH.get() + 1);
        return () -> {
            int depth = SYSTEM_DEPTH.get() - 1;
            if (depth == 0) {
                SYSTEM_DEPTH.remove();
            } else {
                SYSTEM_DEPTH.set(depth);
            }
        };
    }

    public static <T> T callAsSystem(Supplier<T> action) {
        try (SystemAccess ignored = openSystemAccess()) {
            return action.get();
        }
    }

    @FunctionalInterface
    public interface SystemAccess extends AutoCloseable {
        @Override
        void close();
    }
}
