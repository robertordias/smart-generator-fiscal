package br.com.fiscal.unit.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.domain.Permissions;
import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.security.RequestLimits;
import br.com.fiscal.security.authentication.SecuritySettings;
import br.com.fiscal.security.authorization.PermissionPolicy;
import br.com.fiscal.security.tenant.TenantContext;

import org.junit.jupiter.api.*;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.*;
import java.util.UUID;

@Tag("unit")
class SecurityPolicyTest {
    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void viewerCannotIssueOrManageSecrets() {
        assertTrue(Permissions.forRole("VIEWER").contains("fiscal:read"));
        assertFalse(Permissions.forRole("VIEWER").contains("fiscal:issue"));
        assertFalse(Permissions.forRole("OPERATOR").contains("certificate:manage"));
        assertTrue(Permissions.forRole("unknown").isEmpty());
        assertFalse(
                Permissions.effective("VIEWER", java.util.List.of("*", "invented")).contains("*"));
    }

    @Test
    void accountFromAnotherTenantIsDeniedEvenWithAdminRole() {
        var actor =
                new Account("same@example.test", "", UUID.randomUUID(), null, "GESTOR", "Admin");
        var other =
                new Account("same@example.test", "", UUID.randomUUID(), null, "GESTOR", "Admin");
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                actor, null, actor.getAuthorities()));
        var policy = new PermissionPolicy();
        assertTrue(policy.allowed(actor, "fiscal:issue"));
        assertFalse(policy.allowed(other, "fiscal:issue"));
        assertFalse(policy.allowed(null, "fiscal:read"));
    }

    @Test
    void limitsExpireAndAreIsolatedByIdentity() {
        Clock clock = mock(Clock.class);
        Instant start = Instant.parse("2026-12-01T12:00:00Z");
        when(clock.instant()).thenReturn(start);
        var limiter = new RequestLimits(clock, new MockEnvironment());
        assertTrue(limiter.allow("alice", 1));
        assertFalse(limiter.allow("alice", 1));
        assertTrue(limiter.allow("bob", 1));
        when(clock.instant()).thenReturn(start.plusSeconds(61));
        assertTrue(limiter.allow("alice", 1));
    }

    @Test
    void tenantScopeRestoresAfterFailure() {
        var first = new Account("first", "", UUID.randomUUID(), null, "GESTOR", "Admin");
        var second = new Account("second", "", UUID.randomUUID(), null, "GESTOR", "Admin");
        try (var outer = TenantContext.use(first)) {
            assertThrows(
                    IllegalStateException.class,
                    () -> {
                        try (var inner = TenantContext.use(second)) {
                            assertSame(second, TenantContext.current());
                            throw new IllegalStateException();
                        }
                    });
            assertSame(first, TenantContext.current());
        }
        assertNull(TenantContext.current());
    }

    @Test
    void productionRejectsLegacyAndInsecureOrigins() {
        assertThrows(
                IllegalStateException.class,
                () ->
                        new SecuritySettings(
                                        new MockEnvironment()
                                                .withProperty("APP_ENVIRONMENT", "production"))
                                .validate());
        var env =
                new MockEnvironment()
                        .withProperty("APP_ENVIRONMENT", "production")
                        .withProperty("APP_AUTH_MODE", "oidc")
                        .withProperty("APP_COOKIE_SECURE", "true")
                        .withProperty(
                                "OIDC_ISSUER_URL", "https://identity.example.test/realms/fiscal")
                        .withProperty("APP_PUBLIC_URL", "http://app.example.test");
        assertThrows(IllegalStateException.class, () -> new SecuritySettings(env).validate());
        env.setProperty("APP_PUBLIC_URL", "https://app.example.test");
        assertDoesNotThrow(() -> new SecuritySettings(env).validate());
    }
}
