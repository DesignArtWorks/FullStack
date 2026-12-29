package com.escala.authservice.config;

import com.escala.authservice.security.TenantAccessScope;
import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Tells PostgreSQL which tenant each borrowed connection serves, so Row Level Security also covers
 * native SQL and JdbcTemplate. The scope is rewritten on every borrow, inside or outside a
 * transaction, so nothing left by the previous user of a pooled connection is ever reused.
 */
public class TenantAwareDataSource extends DelegatingDataSource {

    private static final String APPLY_SCOPE =
            "select set_config('app.tenant_scope', ?, false), set_config('app.tenant_id', ?, false)";

    public TenantAwareDataSource(DataSource target) {
        super(target);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return applyScope(super.getConnection());
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return applyScope(super.getConnection(username, password));
    }

    private Connection applyScope(Connection connection) throws SQLException {
        TenantAccessScope scope = TenantAccessScope.current();
        try (var statement = connection.prepareStatement(APPLY_SCOPE)) {
            statement.setString(1, scope.mode().name().toLowerCase(java.util.Locale.ROOT));
            statement.setString(2, scope.tenantId() == null ? "" : scope.tenantId().toString());
            statement.execute();
            return connection;
        } catch (SQLException | RuntimeException exception) {
            connection.close();
            throw exception;
        }
    }
}
