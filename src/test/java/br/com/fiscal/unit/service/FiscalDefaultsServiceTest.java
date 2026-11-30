package br.com.fiscal.unit.service;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.model.FiscalModels.FiscalDefaults;
import br.com.fiscal.repository.FiscalDefaultsRepository;
import br.com.fiscal.service.FiscalDefaultsService;
import br.com.fiscal.service.IssuerService;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class FiscalDefaultsServiceTest {
    @Mock FiscalDefaultsRepository policies;
    @Mock IssuerService issuers;
    @InjectMocks FiscalDefaultsService service;

    @Test
    void createsAVersionWithIssuerLockAndKeepsNbs() {
        when(policies.nextVersion(TENANT, ISSUER)).thenReturn(4);
        var saved = service.defaults(manager(), ISSUER, values());
        assertEquals(4, saved.version());
        assertEquals("109102000", saved.values().nbs());
        var order = inOrder(issuers, policies);
        order.verify(issuers).issuer(manager(), ISSUER, true);
        order.verify(policies).nextVersion(TENANT, ISSUER);
        order.verify(policies).insert(TENANT, ISSUER, saved);
    }

    @Test
    void clientCannotPublishFiscalDefaults() {
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.defaults(client(), ISSUER, values()));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(policies, issuers);
    }

    @Test
    void staleVersionDoesNotOverwriteAnotherAccountantsChanges() {
        when(policies.version(TENANT, ISSUER, defaults().id())).thenReturn(Optional.of(4));
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.updateDefaults(
                                        manager(), ISSUER, defaults().id(), 3, values()));
        assertEquals(409, error.getStatusCode().value());
        verify(policies, never()).update(any(), any(), any());
        verify(policies, never()).nextVersion(any(), any());
    }

    @Test
    void successfulEditKeepsIdentifierAndAdvancesVersion() {
        when(policies.version(TENANT, ISSUER, defaults().id())).thenReturn(Optional.of(3));
        when(policies.nextVersion(TENANT, ISSUER)).thenReturn(5);
        var saved = service.updateDefaults(manager(), ISSUER, defaults().id(), 3, values());
        assertEquals(new FiscalDefaults(defaults().id(), 5, values()), saved);
        verify(policies).update(TENANT, ISSUER, saved);
    }

    @Test
    void resolvesTheExactTenantCompetenceAndServiceVariant() {
        when(policies.effective(TENANT, ISSUER, COMPETENCE, "Padrão"))
                .thenReturn(Optional.of(defaults()));
        assertEquals(defaults(), service.effectiveDefaults(client(), ISSUER, COMPETENCE, "Padrão"));
        verify(issuers).issuer(client(), ISSUER, false);
    }

    @Test
    void missingEffectivePolicyDoesNotFallBackToAnotherDateOrCompany() {
        when(policies.effective(TENANT, ISSUER, COMPETENCE, "Padrão")).thenReturn(Optional.empty());
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.effectiveDefaults(manager(), ISSUER, COMPETENCE, "Padrão"));
        assertEquals(422, error.getStatusCode().value());
    }
}
