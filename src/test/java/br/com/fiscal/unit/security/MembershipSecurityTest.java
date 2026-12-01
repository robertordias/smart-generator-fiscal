package br.com.fiscal.unit.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.infrastructure.JsonCodec;
import br.com.fiscal.model.AuthModels.Account;
import br.com.fiscal.repository.MembershipRepository;
import br.com.fiscal.service.MembershipService;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.*;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Tag("unit")
class MembershipSecurityTest {
    private final MembershipRepository repository = mock(MembershipRepository.class);
    private final UUID tenant = UUID.randomUUID(),
            user = UUID.randomUUID(),
            company = UUID.randomUUID();
    private final Account account =
            new Account("synthetic@example.test", "", tenant, company, "CLIENTE", "Synthetic");

    @BeforeEach
    void prepare() {
        when(repository.userId(account.username())).thenReturn(Optional.of(user));
    }

    private MembershipService service(String mode) {
        return new MembershipService(
                repository,
                new JsonCodec(new ObjectMapper()),
                new MockEnvironment().withProperty("APP_AUTH_MODE", mode));
    }

    @Test
    void revokedLastMembershipCannotRestoreLegacyPrivileges() {
        when(repository.grants(user, tenant)).thenReturn(List.of());
        when(repository.hasMembershipHistory(user, tenant)).thenReturn(true);
        assertThrows(ResponseStatusException.class, () -> service("legacy").resolve(account, null));
    }

    @Test
    void oidcWithoutMembershipIsDenied() {
        when(repository.grants(user, tenant)).thenReturn(List.of());
        assertThrows(ResponseStatusException.class, () -> service("oidc").resolve(account, null));
    }

    @Test
    void unrelatedSelectedCompanyIsDenied() {
        UUID another = UUID.randomUUID();
        when(repository.companyExists(tenant, another)).thenReturn(true);
        when(repository.grants(user, tenant))
                .thenReturn(
                        List.of(
                                new MembershipRepository.Grant(
                                        user, tenant, company, "VIEWER", "[]", false)));
        assertThrows(
                ResponseStatusException.class, () -> service("oidc").resolve(account, another));
    }

    @Test
    void companyViewerGetsReadOnlyPermissions() {
        when(repository.grants(user, tenant))
                .thenReturn(
                        List.of(
                                new MembershipRepository.Grant(
                                        user, tenant, company, "VIEWER", "[]", false)));
        Account resolved = service("oidc").resolve(account, null);
        assertEquals(company, resolved.issuer());
        assertTrue(resolved.mayAccess(company));
        assertFalse(resolved.mayAccess(UUID.randomUUID()));
        assertTrue(resolved.hasPermission("fiscal:read"));
        assertFalse(resolved.hasPermission("fiscal:issue"));
    }
}
