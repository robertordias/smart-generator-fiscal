package br.com.fiscal.unit.service;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.config.NfseSettings;
import br.com.fiscal.integration.*;
import br.com.fiscal.model.CertificateModels;
import br.com.fiscal.model.NfseModels.*;
import br.com.fiscal.repository.NfseRepository;
import br.com.fiscal.service.*;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.*;

import java.time.OffsetDateTime;
import java.util.*;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class NfseAuditFailureTest {
    @Mock NfseRepository repository;
    @Mock IssuerService issuers;
    @Mock DraftService drafts;
    @Mock CertificateService vault;
    @Mock NationalXml xml;
    @Mock NationalGateway gateway;
    @Mock NfseSettings settings;
    @Mock ObjectMapper json;
    @Mock PlatformTransactionManager transactions;
    @Mock TransactionStatus status;
    @InjectMocks NfseService service;

    @Test
    void auditFailureBeforeTransmissionRollsBackAndNeverCallsTheFiscalGateway() {
        UUID id = UUID.randomUUID(), certificate = UUID.randomUUID();
        var note =
                new Note(
                        id,
                        ISSUER,
                        UUID.randomUUID(),
                        "HOMOLOGACAO",
                        "DPS-test",
                        "1",
                        1,
                        "PREPARED",
                        null,
                        null,
                        null,
                        null,
                        false,
                        OffsetDateTime.now(),
                        AMOUNT,
                        COMPETENCE,
                        null);
        when(repository.find(TENANT, null, id)).thenReturn(Optional.of(note));
        when(issuers.issuer(manager(), ISSUER, false)).thenReturn(issuer());
        when(repository.proxies(TENANT, ISSUER))
                .thenReturn(
                        List.of(
                                new Proxy(
                                        ISSUER,
                                        certificate,
                                        "reference",
                                        null,
                                        null,
                                        true,
                                        true,
                                        true,
                                        true,
                                        "DECLARED",
                                        null)));
        when(vault.load(TENANT, certificate))
                .thenReturn(new CertificateModels.Material(null, null, null, new char[0]));
        when(transactions.getTransaction(any())).thenReturn(status);
        when(repository.documentData(TENANT, id))
                .thenReturn(
                        Map.of("CERTIFICATE_ID", certificate, "SIGNED_DPS", "SECRET-SIGNED-XML"));
        when(repository.markSending(TENANT, id, manager().username())).thenReturn(1);
        when(repository.insertAudit(
                        any(),
                        eq(TENANT),
                        eq(id),
                        anyString(),
                        anyString(),
                        any(),
                        eq("ISSUE"),
                        eq("SENDING"),
                        isNull(),
                        anyString(),
                        anyString(),
                        isNull()))
                .thenThrow(new IllegalStateException("audit unavailable"));
        assertThrows(
                IllegalStateException.class,
                () -> service.transmit(manager(), id, new Confirm(issuer().cnpj())));
        verify(transactions).rollback(status);
        verify(transactions, never()).commit(any());
        verifyNoInteractions(gateway);
    }

    @Test
    void cancellationAuditFailureRollsBackBeforeCallingTheFiscalGateway() {
        UUID id = UUID.randomUUID(), certificate = UUID.randomUUID();
        var note =
                new Note(
                        id,
                        ISSUER,
                        UUID.randomUUID(),
                        "HOMOLOGACAO",
                        "DPS-test",
                        "1",
                        1,
                        "AUTHORIZED",
                        "1".repeat(50),
                        "123",
                        null,
                        null,
                        false,
                        OffsetDateTime.now(),
                        AMOUNT,
                        COMPETENCE,
                        null);
        when(repository.find(TENANT, null, id)).thenReturn(Optional.of(note));
        when(issuers.issuer(manager(), ISSUER, false)).thenReturn(issuer());
        when(repository.proxies(TENANT, ISSUER))
                .thenReturn(
                        List.of(
                                new Proxy(
                                        ISSUER,
                                        certificate,
                                        "reference",
                                        null,
                                        null,
                                        true,
                                        true,
                                        true,
                                        true,
                                        "DECLARED",
                                        null)));
        var material = new CertificateModels.Material(null, null, null, new char[0]);
        when(vault.load(TENANT, certificate)).thenReturn(material);
        when(transactions.getTransaction(any())).thenReturn(status);
        when(xml.sign(isNull(), eq("infPedReg"), same(material)))
                .thenReturn("SECRET-SIGNED-CANCEL");
        when(repository.requestCancellation("SECRET-SIGNED-CANCEL", TENANT, id)).thenReturn(1);
        when(repository.insertAudit(
                        any(),
                        eq(TENANT),
                        eq(id),
                        anyString(),
                        anyString(),
                        any(),
                        eq("CANCEL"),
                        eq("CANCELLING"),
                        isNull(),
                        anyString(),
                        anyString(),
                        isNull()))
                .thenThrow(new IllegalStateException("audit unavailable"));
        assertThrows(
                IllegalStateException.class,
                () ->
                        service.cancel(
                                manager(),
                                id,
                                new Cancel("1", "Motivo de teste suficiente", issuer().cnpj())));
        verify(transactions).rollback(status);
        verify(transactions, never()).commit(any());
        verifyNoInteractions(gateway);
    }
}
