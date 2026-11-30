package br.com.fiscal.unit.service;

import static br.com.fiscal.unit.support.Fixtures.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.fiscal.infrastructure.JsonCodec;
import br.com.fiscal.model.FiscalModels.*;
import br.com.fiscal.repository.DraftRepository;
import br.com.fiscal.service.*;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DraftServiceTest {
    @Mock DraftRepository drafts;
    @Mock IssuerService issuers;
    @Mock FiscalDefaultsService policies;
    DraftService service;

    @BeforeEach
    void setUp() {
        // Exercise actual snapshot serialization; only external dependencies are mocked.
        service =
                new DraftService(
                        drafts,
                        issuers,
                        policies,
                        new JsonCodec(new ObjectMapper().findAndRegisterModules()));
    }

    private void effectivePolicy() {
        when(policies.resolve(manager(), ISSUER, COMPETENCE, "Padrão")).thenReturn(defaults());
    }

    @Test
    void prefillsAnImmutableSnapshotFromTheIssuerPolicy() {
        effectivePolicy();
        var saved = service.draft(manager(), "review-key", draftInput());
        assertAll(
                () -> assertEquals("Descrição padrão", saved.snapshot().description()),
                () -> assertEquals("ISSUER_DEFAULT", saved.snapshot().descriptionOrigin()),
                () -> assertEquals(defaults(), saved.snapshot().defaults()),
                () -> assertEquals(3, saved.snapshot().defaults().version()),
                () -> assertEquals("109102000", saved.snapshot().defaults().values().nbs()),
                () -> assertEquals("manager@example.test", saved.snapshot().actor()));
        verify(issuers).issuer(manager(), ISSUER, true);
        verify(drafts).insert(eq(TENANT), eq(saved), eq("review-key"), anyString());
    }

    private Draft existingDraft() {
        effectivePolicy();
        var stored = service.draft(manager(), "review-key", draftInput());
        var hash = ArgumentCaptor.forClass(String.class);
        verify(drafts).insert(eq(TENANT), eq(stored), eq("review-key"), hash.capture());
        when(drafts.previous(TENANT, "review-key"))
                .thenReturn(
                        Optional.of(new DraftRepository.Previous(stored.id(), hash.getValue())));
        clearInvocations(drafts, issuers, policies);
        return stored;
    }

    @Test
    void sameIdempotencyKeyAndContentReturnTheOriginalSnapshotWithoutWritingAgain() {
        var stored = existingDraft();
        when(drafts.find(TENANT, null, stored.id())).thenReturn(Optional.of(stored));
        assertEquals(stored, service.draft(manager(), "review-key", draftInput()));
        verify(drafts, never()).insert(any(), any(), any(), any());
        verifyNoInteractions(policies);
    }

    @Test
    void reusedKeyWithDifferentContentIsAConflictWithoutSideEffects() {
        existingDraft();
        var different = new DraftInput(ISSUER, COMPETENCE, new BigDecimal("200.00"), null, null);
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.draft(manager(), "review-key", different));
        assertEquals(409, error.getStatusCode().value());
        verify(drafts, never()).insert(any(), any(), any(), any());
        verifyNoInteractions(policies);
    }

    @Test
    void descriptionOverrideRequiresJustificationBeforePersisting() {
        effectivePolicy();
        var input = new DraftInput(ISSUER, COMPETENCE, AMOUNT, "Outra descrição", null);
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.draft(manager(), "review-key", input));
        assertEquals(422, error.getStatusCode().value());
        verify(drafts, never()).insert(any(), any(), any(), any());
    }

    @Test
    void clientCannotOverrideTaxesEvenWithAJustification() {
        when(policies.resolve(client(), ISSUER, COMPETENCE, "Padrão")).thenReturn(defaults());
        var input =
                new DraftInput(
                        ISSUER,
                        COMPETENCE,
                        AMOUNT,
                        null,
                        "Quero alterar",
                        "Padrão",
                        commercial(new BigDecimal("2")));
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.draft(client(), "review-key", input));
        assertEquals(403, error.getStatusCode().value());
        verify(drafts, never()).insert(any(), any(), any(), any());
    }

    @Test
    void managerOverrideRetainsTheSourcePolicyForAudit() {
        effectivePolicy();
        var input =
                new DraftInput(
                        ISSUER,
                        COMPETENCE,
                        AMOUNT,
                        null,
                        "Retenção ajustada pelo contador",
                        "Padrão",
                        commercial(new BigDecimal("2")));
        var saved = service.draft(manager(), "review-key", input);
        assertEquals(defaults(), saved.snapshot().sourceDefaults());
        assertTrue(saved.snapshot().defaults().values().issWithheld());
        assertEquals(
                0, new BigDecimal("2").compareTo(saved.snapshot().defaults().values().issRate()));
        assertEquals(
                0, new BigDecimal("98.00").compareTo(saved.snapshot().totals().estimatedNet()));
        assertFalse(defaults().values().issWithheld());
    }

    @Test
    void invalidIdempotencyKeyDoesNotReachPersistenceOrFiscalConfiguration() {
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.draft(manager(), "invalid key", draftInput()));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(drafts, issuers, policies);
    }
}
