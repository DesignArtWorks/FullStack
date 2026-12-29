package com.escala.authservice.config;

import com.escala.authservice.security.AuthenticatedUserPrincipal;
import com.escala.authservice.security.TenantAccessScope;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Tenant boundary of the HTTP layer: rejects identities without a tenant and names the only routes
 * that reach tenant data before a tenant is known. The tenant comes only from the server-validated
 * JWT principal; request parameters and headers are deliberately ignored. The scope itself is
 * applied to the database by {@link TenantPersistenceConfiguration}.
 */
@Component
public class TenantIsolationFilter extends OncePerRequestFilter {

    /** Login, cadastro, recuperacao de senha e webhook assinado do Stripe. */
    private static final List<String> PRE_TENANT_PATHS = List.of("/api/v1/auth/", "/api/v1/billing/webhook");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            if (PRE_TENANT_PATHS.stream().anyMatch(request.getServletPath()::startsWith)) {
                try (var ignored = TenantAccessScope.openSystemAccess()) {
                    filterChain.doFilter(request, response);
                }
                return;
            }
            filterChain.doFilter(request, response);
            return;
        }

        if (!(authentication.getPrincipal() instanceof AuthenticatedUserPrincipal principal)
                || principal.companyId() == null) {
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Tenant ausente no principal autenticado");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
