package br.com.fiscal.unit.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.security.tenant.*;

import org.junit.jupiter.api.*;

import java.sql.*;
import java.util.UUID;

import javax.sql.DataSource;

@Tag("unit")
class TenantDataSourceTest {
    @Test
    void acquiredConnectionGetsFreshContextAndIsResetBeforePoolReturn() throws Exception {
        DataSource pool = mock(DataSource.class);
        Connection physical = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(pool.getConnection()).thenReturn(physical);
        when(physical.prepareStatement(anyString())).thenReturn(statement);
        var source = new TenantDataSource(pool);
        var actor =
                new Account(
                        "synthetic",
                        "",
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "CLIENTE",
                        "Synthetic");
        try (var scope = TenantContext.use(actor);
                var connection = source.getConnection()) {
            connection.prepareStatement("SELECT 1").executeQuery();
            verify(statement).setString(1, actor.tenant().toString());
            verify(statement).setString(2, actor.issuer().toString());
        }
        verify(physical).setReadOnly(false);
        verify(physical).setAutoCommit(true);
        verify(physical).close();
        try (var connection = source.getConnection()) {
            connection.prepareStatement("SELECT 1");
        }
        verify(statement).setString(1, "");
        verify(statement).setString(2, "");
    }

    @Test
    void statementFailureRollsBackInsteadOfCommittingOnClose() throws Exception {
        DataSource pool = mock(DataSource.class);
        Connection physical = mock(Connection.class);
        PreparedStatement statement = mock(PreparedStatement.class);
        when(pool.getConnection()).thenReturn(physical);
        when(physical.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeUpdate()).thenThrow(new SQLException("synthetic"));
        var source = new TenantDataSource(pool);
        try (var connection = source.getConnection()) {
            assertThrows(
                    SQLException.class,
                    () -> connection.prepareStatement("UPDATE synthetic").executeUpdate());
        }
        verify(physical, never()).commit();
        verify(physical, atLeastOnce()).rollback();
        verify(physical).close();
    }
}
