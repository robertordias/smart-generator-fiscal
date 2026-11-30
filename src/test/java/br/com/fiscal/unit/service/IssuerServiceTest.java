package br.com.fiscal.unit.service;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.integration.CnpjRegistry;
import br.com.fiscal.model.FiscalModels.IssuerInput;
import br.com.fiscal.repository.IssuerRepository;
import br.com.fiscal.service.IssuerImportService;
import br.com.fiscal.service.IssuerService;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class IssuerServiceTest {
    @Mock IssuerRepository issuers;
    @Mock IssuerImportService csv;
    @Mock CnpjRegistry registry;
    @InjectMocks IssuerService service;

    @Test
    void clientCannotProbeAnotherIssuerEvenBeforeTheDatabaseLookup() {
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.issuer(client(), UUID.randomUUID(), false));
        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(issuers, csv, registry);
    }

    @Test
    void authorizedLookupAlwaysUsesTheAuthenticatedTenant() {
        when(issuers.find(TENANT, ISSUER, false)).thenReturn(Optional.of(issuer()));
        assertEquals(issuer(), service.issuer(client(), ISSUER, false));
        verify(issuers).find(TENANT, ISSUER, false);
    }

    @Test
    void clientCannotCreateACompany() {
        var input = new IssuerInput("11222333000181", "Empresa", "3550308");
        var error =
                assertThrows(
                        ResponseStatusException.class, () -> service.createIssuer(client(), input));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(issuers);
    }
}
