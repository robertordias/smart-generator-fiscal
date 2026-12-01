package br.com.fiscal.security.tenant;

import org.springframework.jdbc.datasource.DelegatingDataSource;

import java.lang.reflect.*;
import java.sql.*;

import javax.sql.DataSource;

/** SET LOCAL in every acquired transaction; rollback/reset before returning a pooled connection. */
public final class TenantDataSource extends DelegatingDataSource {
    public TenantDataSource(DataSource target) {
        super(target);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return wrap(super.getConnection());
    }

    @Override
    public Connection getConnection(String user, String password) throws SQLException {
        return wrap(super.getConnection(user, password));
    }

    private Connection wrap(Connection physical) throws SQLException {
        physical.setAutoCommit(false);
        class Scope implements InvocationHandler {
            boolean initialized = false, failed = false, closed = false;

            void initialize() throws SQLException {
                if (initialized) return;
                var actor = TenantContext.current();
                try (var statement =
                        physical.prepareStatement(
                                "SELECT"
                                    + " set_config('app.tenant_id',?,true),set_config('app.issuer_id',?,true),set_config('app.all_companies',?,true),set_config('app.user_id',?,true)")) {
                    statement.setString(1, actor == null ? "" : actor.tenant().toString());
                    statement.setString(
                            2,
                            actor == null || actor.issuer() == null
                                    ? ""
                                    : actor.issuer().toString());
                    statement.setString(
                            3, actor != null && actor.allCompanies() ? "true" : "false");
                    statement.setString(
                            4,
                            actor == null || actor.userId() == null
                                    ? ""
                                    : actor.userId().toString());
                    statement.execute();
                }
                initialized = true;
            }

            public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                String name = method.getName();
                if (name.equals("close")) {
                    if (closed) return null;
                    closed = true;
                    try {
                        if (failed) physical.rollback();
                        else physical.commit();
                    } finally {
                        try {
                            physical.rollback();
                            physical.setReadOnly(false);
                            physical.setAutoCommit(true);
                        } finally {
                            physical.close();
                        }
                    }
                    return null;
                }
                if (name.equals("prepareStatement")
                        || name.equals("prepareCall")
                        || name.equals("createStatement")) initialize();
                try {
                    Object result = method.invoke(physical, args);
                    if (name.equals("commit") || name.equals("rollback")) initialized = false;
                    if (result instanceof Statement statement) {
                        Class<?> type =
                                statement instanceof CallableStatement
                                        ? CallableStatement.class
                                        : statement instanceof PreparedStatement
                                                ? PreparedStatement.class
                                                : Statement.class;
                        return Proxy.newProxyInstance(
                                Statement.class.getClassLoader(),
                                new Class<?>[] {type},
                                (statementProxy, statementMethod, statementArgs) -> {
                                    if (statementMethod.getName().equals("getConnection"))
                                        return proxy;
                                    try {
                                        return statementMethod.invoke(statement, statementArgs);
                                    } catch (InvocationTargetException ex) {
                                        if (ex.getCause() instanceof SQLException) failed = true;
                                        throw ex.getCause();
                                    }
                                });
                    }
                    return result;
                } catch (InvocationTargetException ex) {
                    if (ex.getCause() instanceof SQLException) failed = true;
                    throw ex.getCause();
                }
            }
        }
        return (Connection)
                Proxy.newProxyInstance(
                        Connection.class.getClassLoader(),
                        new Class<?>[] {Connection.class},
                        new Scope());
    }
}
