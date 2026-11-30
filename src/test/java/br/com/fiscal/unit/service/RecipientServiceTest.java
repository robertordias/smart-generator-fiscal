package br.com.fiscal.unit.service;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.model.FiscalModels.RecipientLinks;
import br.com.fiscal.model.NfseModels;
import br.com.fiscal.repository.RecipientRepository;
import br.com.fiscal.service.IssuerService;
import br.com.fiscal.service.RecipientService;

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
class RecipientServiceTest {
    @Mock RecipientRepository recipients;
    @Mock IssuerService issuers;
    @InjectMocks RecipientService service;

    @Test
    void invalidTaxIdIsRejectedBeforeWritingTheRecipientOrLink() {
        var input = new NfseModels.Recipient("00000000000000", "Tomador", null, null);
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.createRecipient(manager(), ISSUER, input));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(recipients);
    }

    @Test
    void clientCannotEditARecipientSharedWithAnotherIssuer() {
        var id = UUID.randomUUID();
        when(recipients.lock(TENANT, id)).thenReturn(Optional.of(recipient().taxId()));
        when(recipients.linked(TENANT, id, ISSUER)).thenReturn(true);
        when(recipients.linkedIssuers(TENANT, id)).thenReturn(List.of(ISSUER, UUID.randomUUID()));
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.updateRecipient(client(), ISSUER, id, recipient()));
        assertEquals(403, error.getStatusCode().value());
        verify(recipients, never()).update(any(), any());
    }

    @Test
    void existingLinkIsNotInsertedAgain() {
        var id = UUID.randomUUID();
        when(recipients.lock(TENANT, id)).thenReturn(Optional.of(recipient().taxId()));
        when(recipients.linked(TENANT, id, ISSUER)).thenReturn(true);
        assertEquals(
                0,
                service.linkRecipient(manager(), id, new RecipientLinks(List.of(ISSUER, ISSUER)))
                        .get("linked"));
        verify(recipients, never()).link(any(), any(), any());
        verify(recipients, never()).duplicate(any(), any(), any(), any());
    }

    @Test
    void anotherTenantCannotBeLinkedEvenWhenRecipientExists() {
        var id = UUID.randomUUID();
        var foreignIssuer = UUID.randomUUID();
        when(recipients.lock(TENANT, id)).thenReturn(Optional.of(recipient().taxId()));
        when(issuers.issuer(manager(), foreignIssuer, true))
                .thenThrow(
                        new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                service.linkRecipient(
                                        manager(), id, new RecipientLinks(List.of(foreignIssuer))));
        assertEquals(404, error.getStatusCode().value());
        verify(recipients, never()).link(any(), any(), any());
    }
}
