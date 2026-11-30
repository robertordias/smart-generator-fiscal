package br.com.fiscal.unit.service;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.model.AuthModels.Credentials;
import br.com.fiscal.service.AuthService;
import br.com.fiscal.service.LoginSessionService;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;

import java.time.Instant;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock AuthenticationManager authentication;
    @Mock LoginSessionService sessions;
    @InjectMocks AuthService service;

    @Test
    void rotatesAnOldSessionOnlyAfterSuccessfulAuthentication() {
        var session =
                new LoginSessionService.Session(
                        manager(), "csrf-test", Instant.parse("2026-11-30T23:00:00Z"));
        var issued = new LoginSessionService.Issued("new-session", session);
        when(authentication.authenticate(any()))
                .thenReturn(
                        UsernamePasswordAuthenticationToken.authenticated(
                                manager(), null, manager().getAuthorities()));
        when(sessions.create(manager())).thenReturn(issued);
        assertEquals(
                issued,
                service.login(
                        new Credentials(" MANAGER@EXAMPLE.TEST ", "synthetic-password"),
                        "old-session"));
        var credentials = ArgumentCaptor.forClass(Authentication.class);
        verify(authentication).authenticate(credentials.capture());
        assertEquals("manager@example.test", credentials.getValue().getName());
        assertFalse(credentials.getValue().isAuthenticated());
        var order = inOrder(authentication, sessions);
        order.verify(authentication).authenticate(any());
        order.verify(sessions).revoke("old-session");
        order.verify(sessions).create(manager());
    }

    @Test
    void invalidPasswordDoesNotRevokeAnExistingSessionOrCreateANewOne() {
        when(authentication.authenticate(any()))
                .thenThrow(new BadCredentialsException("Credenciais inválidas"));
        assertThrows(
                BadCredentialsException.class,
                () ->
                        service.login(
                                new Credentials("manager@example.test", "wrong-password"),
                                "existing-session"));
        verifyNoInteractions(sessions);
    }

    @Test
    void logoutRevokesExactlyTheProvidedSession() {
        service.logout("current-session");
        verify(sessions).revoke("current-session");
        verifyNoMoreInteractions(sessions);
    }
}
