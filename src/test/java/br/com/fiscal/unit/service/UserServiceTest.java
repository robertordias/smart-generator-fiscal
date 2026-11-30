package br.com.fiscal.unit.service;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.repository.UserRepository;
import br.com.fiscal.service.UserService;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock UserRepository users;
    @Mock BCryptPasswordEncoder encoder;
    @InjectMocks UserService service;

    @Test
    void normalizesEmailBeforeLookingUpAnActiveUser() {
        when(users.activeByEmail("manager@example.test")).thenReturn(Optional.of(manager()));
        assertEquals(manager(), service.loadByEmail("  MANAGER@EXAMPLE.TEST  "));
        verify(users).activeByEmail("manager@example.test");
        verifyNoInteractions(encoder);
    }

    @Test
    void missingUserDoesNotRevealWhetherAnEmailExists() {
        when(users.activeByEmail("missing@example.test")).thenReturn(Optional.empty());
        var error =
                assertThrows(
                        UsernameNotFoundException.class,
                        () -> service.loadByEmail("missing@example.test"));
        assertEquals("Credenciais inválidas", error.getMessage());
    }

    @Test
    void createsTheFirstManagerWithEncodedPasswordOnly() {
        var env =
                new MockEnvironment()
                        .withProperty("APP_ADMIN_EMAIL", " MANAGER@EXAMPLE.TEST ")
                        .withProperty("APP_ADMIN_PASSWORD", "synthetic-password")
                        .withProperty("APP_TENANT_ID", TENANT.toString());
        when(encoder.encode("synthetic-password")).thenReturn("encoded-password");
        service.initializeFirstUser(env);
        verify(users)
                .insertManager(
                        any(),
                        eq(TENANT),
                        eq("manager@example.test"),
                        eq("Contador"),
                        eq("encoded-password"));
    }

    @Test
    void neverOverwritesAnExistingUserFromEnvironmentVariables() {
        var env = new MockEnvironment().withProperty("APP_ADMIN_EMAIL", "manager@example.test");
        when(users.count()).thenReturn(1L);
        service.initializeFirstUser(env);
        verify(users, never()).insertManager(any(), any(), any(), any(), any());
        verifyNoInteractions(encoder);
    }

    @ParameterizedTest
    @ValueSource(strings = {"short", "ááááááááááááááááááááááááááááááááááááá"})
    void rejectsShortOrOver72BytePasswordsBeforePersisting(String password) {
        var env =
                new MockEnvironment()
                        .withProperty("APP_ADMIN_EMAIL", "manager@example.test")
                        .withProperty("APP_ADMIN_PASSWORD", password);
        assertThrows(IllegalArgumentException.class, () -> service.initializeFirstUser(env));
        verify(users, never()).insertManager(any(), any(), any(), any(), any());
        verifyNoInteractions(encoder);
    }
}
