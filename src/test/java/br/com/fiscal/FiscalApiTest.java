package br.com.fiscal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.fiscal.model.AuthModels;
import br.com.fiscal.model.FiscalModels;
import br.com.fiscal.model.NfseModels;
import br.com.fiscal.service.DraftService;
import br.com.fiscal.service.FiscalDefaultsService;
import br.com.fiscal.service.IssuerService;
import br.com.fiscal.service.RecipientService;

import com.fasterxml.jackson.databind.*;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@SpringBootTest(
        properties = {
            "APP_ADMIN_PASSWORD=test-password-123",
            "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1"
        })
@AutoConfigureMockMvc
@Tag("integration")
class FiscalApiTest extends DatabaseTestSupport {
    @Autowired IssuerService issuerService;
    @Autowired RecipientService recipientService;
    @Autowired FiscalDefaultsService fiscalDefaultsService;
    @Autowired DraftService draftService;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired org.springframework.jdbc.core.JdbcTemplate recipientDb;
    final AuthModels.Account manager =
            new AuthModels.Account(
                    "contador@example.test",
                    "unused",
                    UUID.fromString("00000000-0000-0000-0000-000000000001"),
                    null,
                    "GESTOR");
    final String basic =
            "Basic "
                    + Base64.getEncoder()
                            .encodeToString(
                                    "contador@example.test:test-password-123"
                                            .getBytes(java.nio.charset.StandardCharsets.UTF_8));

    FiscalModels.Issuer createIssuer() {
        String cnpj =
                String.format(
                        "%014d",
                        Math.abs(UUID.randomUUID().getLeastSignificantBits() % 100000000000000L));
        return issuerService.createIssuer(
                manager, new FiscalModels.IssuerInput(cnpj, "Empresa teste", "3550308"));
    }

    FiscalModels.DefaultsInput policy(LocalDate date, String description) {
        return new FiscalModels.DefaultsInput(
                date,
                "01.01",
                "010101",
                "6201501",
                description,
                new BigDecimal("5"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                false);
    }

    FiscalModels.DefaultsInput variant(LocalDate date, String name, boolean withheld, String nbs) {
        return new FiscalModels.DefaultsInput(
                date,
                "01.01",
                "010101",
                "6201501",
                "Serviço de teste",
                new BigDecimal("5"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                withheld,
                name,
                nbs);
    }

    @Test
    void fillsAddressFromImportedCompanyOnlyInSameOffice() {
        var source = createIssuer();
        var issuer = createIssuer();
        recipientDb.update(
                "INSERT INTO"
                    + " issuer_registration(tenant_id,issuer_id,trade_name,state_registration,municipal_registration,cnae,taxation_reference,street,address_number,complement,zip,neighborhood,city,uf,phone,email)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                manager.tenant(),
                source.id(),
                "",
                "",
                "",
                "",
                "",
                "Rua importada",
                "25",
                "",
                "01001000",
                "Centro",
                "São Paulo",
                "SP",
                "",
                "");
        // Valid document for a tomador, with an issuer registration in this office.
        recipientDb.update("UPDATE issuer SET cnpj=? WHERE id=?", "11222333000181", source.id());
        var saved =
                recipientService.createRecipient(
                        manager,
                        issuer.id(),
                        new NfseModels.Recipient("11222333000181", "Empresa tomadora", null, null));
        assertEquals(
                "Rua importada",
                recipientService
                        .recipients(manager, issuer.id())
                        .getFirst()
                        .values()
                        .address()
                        .street());
        var own =
                new NfseModels.Address("3550308", "01002000", "Endereço específico", "7", "Bairro");
        recipientService.updateRecipient(
                manager,
                issuer.id(),
                saved.id(),
                new NfseModels.Recipient("11222333000181", "Empresa tomadora", null, own));
        assertEquals(
                own,
                recipientService.recipients(manager, issuer.id()).getFirst().values().address());
        var foreign = new AuthModels.Account("outro", "", UUID.randomUUID(), null, "GESTOR");
        var foreignIssuer =
                issuerService.createIssuer(
                        foreign,
                        new FiscalModels.IssuerInput(
                                "12345678000195", "Outro escritório", "3550308"));
        recipientService.createRecipient(
                foreign,
                foreignIssuer.id(),
                new NfseModels.Recipient("11222333000181", "Sem endereço", null, null));
        assertNull(
                recipientService
                        .recipients(foreign, foreignIssuer.id())
                        .getFirst()
                        .values()
                        .address());
    }

    @Test
    void sharesRecipientAcrossIssuersAndKeepsOfficeAndClientIsolation() throws Exception {
        var first = createIssuer();
        var second = createIssuer();
        var third = createIssuer();
        var input =
                new NfseModels.Recipient(
                        "52998224725", "Tomador compartilhado", "original@example.com", null);
        var saved = recipientService.createRecipient(manager, first.id(), input);
        var path = "/api/recipients/" + saved.id() + "/issuers";
        var body =
                json.writeValueAsString(
                        new FiscalModels.RecipientLinks(List.of(first.id(), second.id())));
        mvc.perform(
                        post(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("linked").value(1));
        mvc.perform(
                        post(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("linked").value(0));
        assertEquals(saved, recipientService.recipients(manager, second.id()).getFirst());
        assertTrue(recipientService.recipients(manager, third.id()).isEmpty());
        var client =
                new AuthModels.Account("cliente", "", manager.tenant(), second.id(), "CLIENTE");
        assertEquals(saved, recipientService.recipients(client, second.id()).getFirst());
        assertEquals(
                403,
                assertThrows(
                                ResponseStatusException.class,
                                () -> recipientService.recipientCatalog(client))
                        .getStatusCode()
                        .value());
        assertEquals(
                403,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        recipientService.linkRecipient(
                                                client,
                                                saved.id(),
                                                new FiscalModels.RecipientLinks(
                                                        List.of(third.id()))))
                        .getStatusCode()
                        .value());
        assertEquals(
                403,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        recipientService.updateRecipient(
                                                client, second.id(), saved.id(), input))
                        .getStatusCode()
                        .value());
        var changed =
                new NfseModels.Recipient(
                        input.taxId(), "Nome corrigido", "corrigido@example.com", null);
        recipientService.updateRecipient(manager, second.id(), saved.id(), changed);
        assertEquals(changed, recipientService.recipients(manager, first.id()).getFirst().values());
        assertEquals(
                changed, recipientService.recipients(manager, second.id()).getFirst().values());
        assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () -> recipientService.createRecipient(manager, second.id(), input));
        var foreign = new AuthModels.Account("outro", "", UUID.randomUUID(), null, "GESTOR");
        assertTrue(recipientService.recipientCatalog(foreign).isEmpty());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        recipientService.linkRecipient(
                                                foreign,
                                                saved.id(),
                                                new FiscalModels.RecipientLinks(
                                                        List.of(second.id()))))
                        .getStatusCode()
                        .value());
        var foreignIssuer =
                issuerService.createIssuer(
                        foreign,
                        new FiscalModels.IssuerInput(
                                "11222333000181", "Outra carteira", "3550308"));
        mvc.perform(
                        post(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        json.writeValueAsString(
                                                new FiscalModels.RecipientLinks(
                                                        List.of(third.id(), foreignIssuer.id())))))
                .andExpect(status().isNotFound());
        assertTrue(recipientService.recipients(manager, third.id()).isEmpty());
        recipientService.createRecipient(manager, third.id(), input);
        mvc.perform(
                        post(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        json.writeValueAsString(
                                                new FiscalModels.RecipientLinks(
                                                        List.of(third.id())))))
                .andExpect(status().isConflict());
        mvc.perform(
                        post(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"issuerIds\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void editsNbsWithSameValidityPreservesSnapshotsAndRejectsStaleOrUnauthorizedEdits()
            throws Exception {
        var issuer = createIssuer();
        var date = LocalDate.of(2026, 1, 1);
        var original =
                fiscalDefaultsService.defaults(
                        manager, issuer.id(), variant(date, "Padrão", false, "115011000"));
        var draft =
                draftService.draft(
                        manager,
                        UUID.randomUUID().toString(),
                        new FiscalModels.DraftInput(issuer.id(), date, BigDecimal.TEN, null, null));
        var changed = variant(date, "Padrão", false, "115012000");
        var path =
                "/api/issuers/"
                        + issuer.id()
                        + "/defaults/"
                        + original.id()
                        + "?version="
                        + original.version();
        mvc.perform(
                        put(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsString(changed)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("values.nbs").value("115012000"));
        assertEquals(
                "115012000",
                fiscalDefaultsService.effectiveDefaults(manager, issuer.id(), date).values().nbs());
        assertEquals(
                "115011000",
                draftService.getDraft(manager, draft.id()).snapshot().defaults().values().nbs());
        var fresh =
                draftService.draft(
                        manager,
                        UUID.randomUUID().toString(),
                        new FiscalModels.DraftInput(issuer.id(), date, BigDecimal.TEN, null, null));
        assertEquals("115012000", fresh.snapshot().defaults().values().nbs());
        mvc.perform(
                        put(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsString(changed)))
                .andExpect(status().isConflict());
        mvc.perform(
                        put(path)
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        json.writeValueAsString(
                                                variant(date, "Padrão", false, "123"))))
                .andExpect(status().isBadRequest());
        var client =
                new AuthModels.Account("cliente", "", manager.tenant(), issuer.id(), "CLIENTE");
        assertEquals(
                403,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        fiscalDefaultsService.updateDefaults(
                                                client, issuer.id(), original.id(), 2, changed))
                        .getStatusCode()
                        .value());
        var other = createIssuer();
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        fiscalDefaultsService.updateDefaults(
                                                manager, other.id(), original.id(), 2, changed))
                        .getStatusCode()
                        .value());
        var foreign = new AuthModels.Account("outro", "", UUID.randomUUID(), null, "GESTOR");
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        fiscalDefaultsService.updateDefaults(
                                                foreign, issuer.id(), original.id(), 2, changed))
                        .getStatusCode()
                        .value());
        var conflicting =
                fiscalDefaultsService.defaults(
                        manager, issuer.id(), variant(date, "Outro", false, ""));
        assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () ->
                        fiscalDefaultsService.updateDefaults(
                                manager,
                                issuer.id(),
                                conflicting.id(),
                                conflicting.version(),
                                changed));
    }

    @Test
    void preservesCommercialFormRecalculatesTotalsAndRequiresReasonForTaxOverrides() {
        var issuer = createIssuer();
        fiscalDefaultsService.defaults(
                manager, issuer.id(), policy(LocalDate.of(2026, 1, 1), "Serviço original"));
        var commercial = InvoiceFormTest.details(false, "0", "0");
        var draft =
                draftService.draft(
                        manager,
                        UUID.randomUUID().toString(),
                        new FiscalModels.DraftInput(
                                issuer.id(),
                                LocalDate.of(2026, 11, 11),
                                new BigDecimal("1000"),
                                null,
                                null,
                                "Padrão",
                                commercial));
        var stored = draftService.getDraft(manager, draft.id()).snapshot();
        assertEquals(commercial, stored.commercial());
        assertEquals(new BigDecimal("1000.00"), stored.totals().estimatedNet());
        assertTrue(stored.description().contains("4 x R$ 250.00"));
        assertThrows(
                ResponseStatusException.class,
                () ->
                        draftService.draft(
                                manager,
                                UUID.randomUUID().toString(),
                                new FiscalModels.DraftInput(
                                        issuer.id(),
                                        LocalDate.of(2026, 11, 11),
                                        new BigDecimal("999"),
                                        null,
                                        null,
                                        "Padrão",
                                        commercial)));
        var changed = InvoiceFormTest.details(true, "100", "10");
        assertThrows(
                ResponseStatusException.class,
                () ->
                        draftService.draft(
                                manager,
                                UUID.randomUUID().toString(),
                                new FiscalModels.DraftInput(
                                        issuer.id(),
                                        LocalDate.of(2026, 11, 11),
                                        new BigDecimal("1000"),
                                        null,
                                        null,
                                        "Padrão",
                                        changed)));
        var adjusted =
                draftService.draft(
                        manager,
                        UUID.randomUUID().toString(),
                        new FiscalModels.DraftInput(
                                issuer.id(),
                                LocalDate.of(2026, 11, 11),
                                new BigDecimal("1000"),
                                null,
                                "Retenções confirmadas para este tomador",
                                "Padrão",
                                changed));
        assertNotNull(adjusted.snapshot().sourceDefaults());
        assertTrue(adjusted.snapshot().defaults().values().issWithheld());
        assertFalse(
                fiscalDefaultsService
                        .effectiveDefaults(manager, issuer.id(), LocalDate.of(2026, 11, 11))
                        .values()
                        .issWithheld());
        assertEquals(
                new BigDecimal("717.65"),
                draftService.getDraft(manager, adjusted.id()).snapshot().totals().estimatedNet());
    }

    @Test
    void supportsSameServiceCodeAndDateInNamedRetentionVariantsWithIndependentHistory() {
        var a =
                new AuthModels.Account(
                        "contador@example.test", "", UUID.randomUUID(), null, "GESTOR");
        var issuer =
                issuerService.createIssuer(
                        a, new FiscalModels.IssuerInput("12345678000195", "Variações", "3550308"));
        var start = LocalDate.of(2026, 1, 1);
        fiscalDefaultsService.defaults(
                a, issuer.id(), variant(start, "Anexo III — sem retenção", false, "115011000"));
        var retained =
                fiscalDefaultsService.defaults(
                        a,
                        issuer.id(),
                        variant(start, "Anexo III — com retenção", true, "115011000"));
        assertEquals(2, fiscalDefaultsService.services(a, issuer.id(), start).size());
        assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () ->
                        fiscalDefaultsService.defaults(
                                a,
                                issuer.id(),
                                variant(start, "Anexo III — com retenção", true, "115011000")));
        var draft =
                draftService.draft(
                        a,
                        UUID.randomUUID().toString(),
                        new FiscalModels.DraftInput(
                                issuer.id(),
                                start,
                                BigDecimal.TEN,
                                null,
                                null,
                                "Anexo III — com retenção"));
        assertEquals(retained.id(), draft.snapshot().defaults().id());
        assertTrue(draft.snapshot().defaults().values().issWithheld());
        assertEquals("115011000", draft.snapshot().defaults().values().nbs());
        fiscalDefaultsService.defaults(
                a,
                issuer.id(),
                variant(start.plusMonths(1), "Anexo III — com retenção", false, "115012000"));
        assertEquals(
                "115012000",
                fiscalDefaultsService
                        .effectiveDefaults(
                                a, issuer.id(), start.plusMonths(1), "Anexo III — com retenção")
                        .values()
                        .nbs());
        assertEquals(
                "115011000",
                draftService.getDraft(a, draft.id()).snapshot().defaults().values().nbs());
        assertTrue(
                draftService.getDraft(a, draft.id()).snapshot().defaults().values().issWithheld());
        var client = new AuthModels.Account("cliente", "", a.tenant(), issuer.id(), "CLIENTE");
        assertEquals(2, fiscalDefaultsService.services(client, issuer.id(), start).size());
        var foreign = new AuthModels.Account("outro", "", UUID.randomUUID(), null, "GESTOR");
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> fiscalDefaultsService.services(foreign, issuer.id(), start))
                        .getStatusCode()
                        .value());
    }

    @Test
    void savesAndUpdatesRecipientsWithinIssuerScopeAndRejectsDuplicateAndInvalidTaxIds() {
        var a =
                new AuthModels.Account(
                        "contador@example.test", "", UUID.randomUUID(), null, "GESTOR");
        var first =
                issuerService.createIssuer(
                        a, new FiscalModels.IssuerInput("12345678000195", "Primeiro", "3550308"));
        var second =
                issuerService.createIssuer(
                        a, new FiscalModels.IssuerInput("11222333000181", "Segundo", "3550308"));
        var address = new NfseModels.Address("3550308", "01001000", "Rua de teste", "1", "Centro");
        var input =
                new NfseModels.Recipient(
                        "52998224725", "Tomador inicial", "inicial@example.com", address);
        var saved = recipientService.createRecipient(a, first.id(), input);
        assertEquals(1, recipientService.recipients(a, first.id()).size());
        assertTrue(recipientService.recipients(a, second.id()).isEmpty());
        assertThrows(
                org.springframework.dao.DataIntegrityViolationException.class,
                () -> recipientService.createRecipient(a, first.id(), input));
        assertThrows(
                ResponseStatusException.class,
                () ->
                        recipientService.createRecipient(
                                a,
                                first.id(),
                                new NfseModels.Recipient("00000000000", "Inválido", null, null)));
        var changed =
                new NfseModels.Recipient(
                        input.taxId(), "Tomador atualizado", "atualizado@example.com", address);
        recipientService.updateRecipient(a, first.id(), saved.id(), changed);
        assertEquals(changed, recipientService.recipients(a, first.id()).getFirst().values());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        recipientService.updateRecipient(
                                                a, second.id(), saved.id(), changed))
                        .getStatusCode()
                        .value());
        var client = new AuthModels.Account("cliente", "", a.tenant(), first.id(), "CLIENTE");
        assertEquals(1, recipientService.recipients(client, first.id()).size());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> recipientService.recipients(client, second.id()))
                        .getStatusCode()
                        .value());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> recipientService.createRecipient(client, second.id(), input))
                        .getStatusCode()
                        .value());
        var foreign = new AuthModels.Account("outro", "", UUID.randomUUID(), null, "GESTOR");
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> recipientService.recipients(foreign, first.id()))
                        .getStatusCode()
                        .value());
    }

    @Test
    void validatesNbsAndRecipientAddressOverHttpAndReadsLegacySnapshots() throws Exception {
        var issuer = createIssuer();
        var nullItem =
                (com.fasterxml.jackson.databind.node.ObjectNode)
                        json.valueToTree(
                                new FiscalModels.DraftInput(
                                        issuer.id(),
                                        LocalDate.of(2026, 11, 11),
                                        new BigDecimal("1000"),
                                        null,
                                        null,
                                        "Padrão",
                                        InvoiceFormTest.details(false, "0", "0")));
        ((com.fasterxml.jackson.databind.node.ObjectNode) nullItem.get("commercial"))
                .putArray("items")
                .addNull();
        mvc.perform(
                        post("/api/drafts")
                                .header("Authorization", basic)
                                .header("Idempotency-Key", UUID.randomUUID().toString())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsBytes(nullItem)))
                .andExpect(status().isBadRequest());
        var invalid = json.valueToTree(variant(LocalDate.now(), "Variação", false, "123"));
        mvc.perform(
                        post("/api/issuers/" + issuer.id() + "/defaults")
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsBytes(invalid)))
                .andExpect(status().isBadRequest());
        mvc.perform(
                        post("/api/issuers/" + issuer.id() + "/recipients")
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"taxId\":\"52998224725\",\"name\":\"Tomador\",\"address\":{\"municipality\":\"1\",\"zip\":\"12\",\"street\":\"Rua\",\"number\":\"1\",\"neighborhood\":\"Centro\"}}"))
                .andExpect(status().isBadRequest());
        var legacy =
                (com.fasterxml.jackson.databind.node.ObjectNode)
                        json.valueToTree(policy(LocalDate.now(), "Legado"));
        legacy.remove("variantName");
        legacy.remove("nbs");
        var decoded = json.treeToValue(legacy, FiscalModels.DefaultsInput.class);
        assertEquals("Padrão", decoded.variantName());
        assertEquals("", decoded.nbs());
    }

    @Test
    void selectsByCompetenceAndPreservesHistoricalSnapshot() {
        var issuer = createIssuer();
        var old =
                fiscalDefaultsService.defaults(
                        manager, issuer.id(), policy(LocalDate.of(2026, 1, 1), "Original"));
        var draft =
                draftService.draft(
                        manager,
                        UUID.randomUUID().toString(),
                        new FiscalModels.DraftInput(
                                issuer.id(),
                                LocalDate.of(2026, 2, 1),
                                new BigDecimal("1000.00"),
                                null,
                                null));
        fiscalDefaultsService.defaults(
                manager, issuer.id(), policy(LocalDate.of(2026, 3, 1), "Nova descrição"));
        assertEquals(
                old.id(),
                fiscalDefaultsService
                        .effectiveDefaults(manager, issuer.id(), LocalDate.of(2026, 2, 28))
                        .id());
        assertEquals(
                2,
                fiscalDefaultsService
                        .effectiveDefaults(manager, issuer.id(), LocalDate.of(2026, 3, 1))
                        .version());
        assertEquals(
                "Original", draftService.getDraft(manager, draft.id()).snapshot().description());
        assertEquals("ISSUER_DEFAULT", draft.snapshot().descriptionOrigin());
        assertFalse(draft.snapshot().defaults().values().issWithheld());
    }

    @Test
    void rejectsMissingPolicyAndRequiresOverrideReason() {
        var issuer = createIssuer();
        assertEquals(
                422,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        fiscalDefaultsService.effectiveDefaults(
                                                manager, issuer.id(), LocalDate.of(2025, 1, 1)))
                        .getStatusCode()
                        .value());
        fiscalDefaultsService.defaults(
                manager, issuer.id(), policy(LocalDate.of(2026, 1, 1), "Original"));
        assertThrows(
                ResponseStatusException.class,
                () ->
                        draftService.draft(
                                manager,
                                "override-missing",
                                new FiscalModels.DraftInput(
                                        issuer.id(),
                                        LocalDate.of(2026, 1, 1),
                                        BigDecimal.TEN,
                                        "Outra",
                                        null)));
        var draft =
                draftService.draft(
                        manager,
                        "override-ok",
                        new FiscalModels.DraftInput(
                                issuer.id(),
                                LocalDate.of(2026, 1, 1),
                                BigDecimal.TEN,
                                "Outra",
                                "Ajuste da prestação"));
        assertEquals("MANUAL", draft.snapshot().descriptionOrigin());
    }

    @Test
    void idempotencyReturnsSameDraftAndRejectsChangedPayload() {
        var issuer = createIssuer();
        fiscalDefaultsService.defaults(
                manager, issuer.id(), policy(LocalDate.of(2026, 1, 1), "Original"));
        String key = UUID.randomUUID().toString();
        var input =
                new FiscalModels.DraftInput(
                        issuer.id(), LocalDate.of(2026, 1, 1), BigDecimal.TEN, null, null);
        var first = draftService.draft(manager, key, input);
        assertEquals(first.id(), draftService.draft(manager, key, input).id());
        assertEquals(
                409,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        draftService.draft(
                                                manager,
                                                key,
                                                new FiscalModels.DraftInput(
                                                        issuer.id(),
                                                        input.competence(),
                                                        BigDecimal.ONE,
                                                        null,
                                                        null)))
                        .getStatusCode()
                        .value());
    }

    @Test
    void isolatesTenantsAndRestrictsClientsToTheirIssuer() {
        var issuer = createIssuer();
        var other = createIssuer();
        var foreign = new AuthModels.Account("other", "", UUID.randomUUID(), null, "GESTOR");
        var client = new AuthModels.Account("client", "", manager.tenant(), issuer.id(), "CLIENTE");
        assertTrue(issuerService.issuers(foreign).isEmpty());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        fiscalDefaultsService.effectiveDefaults(
                                                foreign, issuer.id(), LocalDate.now()))
                        .getStatusCode()
                        .value());
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        fiscalDefaultsService.effectiveDefaults(
                                                client, other.id(), LocalDate.now()))
                        .getStatusCode()
                        .value());
        assertEquals(
                403,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        fiscalDefaultsService.defaults(
                                                client,
                                                issuer.id(),
                                                policy(LocalDate.now(), "Proibido")))
                        .getStatusCode()
                        .value());
        fiscalDefaultsService.defaults(
                manager, issuer.id(), policy(LocalDate.of(2026, 1, 1), "Original"));
        var draft =
                draftService.draft(
                        client,
                        UUID.randomUUID().toString(),
                        new FiscalModels.DraftInput(
                                issuer.id(), LocalDate.of(2026, 1, 1), BigDecimal.TEN, null, null));
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> draftService.getDraft(foreign, draft.id()))
                        .getStatusCode()
                        .value());
        var otherClient =
                new AuthModels.Account("otherClient", "", manager.tenant(), other.id(), "CLIENTE");
        assertEquals(
                404,
                assertThrows(
                                ResponseStatusException.class,
                                () -> draftService.getDraft(otherClient, draft.id()))
                        .getStatusCode()
                        .value());
    }

    @Test
    void httpAuthenticationAndValidation() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me").header("Authorization", basic))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("GESTOR"));
        mvc.perform(
                        post("/api/issuers")
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"cnpj\":\"invalid\",\"name\":\"\",\"municipality\":\"0\"}"))
                .andExpect(status().isBadRequest());
        var issuer = createIssuer();
        var policy =
                (com.fasterxml.jackson.databind.node.ObjectNode)
                        json.valueToTree(policy(LocalDate.of(2026, 1, 1), "Teste"));
        policy.put("issRate", -1);
        mvc.perform(
                        post("/api/issuers/" + issuer.id() + "/defaults")
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsString(policy)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateEffectiveDateReturnsConflict() throws Exception {
        var issuer = createIssuer();
        var policy = policy(LocalDate.of(2026, 1, 1), "Teste");
        fiscalDefaultsService.defaults(manager, issuer.id(), policy);
        mvc.perform(
                        post("/api/issuers/" + issuer.id() + "/defaults")
                                .header("Authorization", basic)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsString(policy)))
                .andExpect(status().isConflict());
    }

    @Test
    void listsAndSummarizesOnlyAuthorizedDraftsWithPaginationAndCompetenceFilters() {
        var a = new AuthModels.Account("a", "", UUID.randomUUID(), null, "GESTOR");
        var b = new AuthModels.Account("b", "", UUID.randomUUID(), null, "GESTOR");
        var first =
                issuerService.createIssuer(
                        a, new FiscalModels.IssuerInput("12345678000195", "Primeira", "3550308"));
        var second =
                issuerService.createIssuer(
                        a, new FiscalModels.IssuerInput("12345678000276", "Segunda", "3550308"));
        fiscalDefaultsService.defaults(a, first.id(), policy(LocalDate.of(2026, 1, 1), "A"));
        fiscalDefaultsService.defaults(a, second.id(), policy(LocalDate.of(2026, 1, 1), "B"));
        draftService.draft(
                a,
                "first",
                new FiscalModels.DraftInput(
                        first.id(),
                        LocalDate.of(2026, 11, 1),
                        new BigDecimal("100.00"),
                        null,
                        null));
        draftService.draft(
                a,
                "second",
                new FiscalModels.DraftInput(
                        second.id(),
                        LocalDate.of(2026, 10, 1),
                        new BigDecimal("200.00"),
                        null,
                        null));
        var page = draftService.drafts(a, null, null, null, 0, 1);
        assertEquals(2, page.total());
        assertEquals(1, page.items().size());
        assertEquals(1, draftService.drafts(a, null, null, null, 1, 1).items().size());
        assertTrue(draftService.drafts(a, null, null, null, 2, 1).items().isEmpty());
        assertEquals(
                1,
                draftService
                        .drafts(
                                a,
                                null,
                                LocalDate.of(2026, 11, 1),
                                LocalDate.of(2026, 11, 30),
                                0,
                                10)
                        .total());
        var overview = draftService.dashboard(a, null, LocalDate.of(2026, 11, 11));
        assertEquals(2, overview.companies());
        assertEquals(2, overview.drafts());
        assertEquals(0, new BigDecimal("300.00").compareTo(overview.draftAmount()));
        assertEquals(1, overview.monthDrafts());
        assertEquals(0, new BigDecimal("100.00").compareTo(overview.monthAmount()));
        assertEquals(0, draftService.drafts(b, null, null, null, 0, 10).total());
        assertEquals(0, draftService.dashboard(b, null, LocalDate.of(2026, 11, 11)).drafts());
        var client = new AuthModels.Account("client", "", a.tenant(), first.id(), "CLIENTE");
        assertEquals(1, draftService.drafts(client, null, null, null, 0, 10).total());
        assertEquals(
                1, draftService.dashboard(client, null, LocalDate.of(2026, 11, 11)).companies());
        assertEquals(1, draftService.dashboard(client, null, LocalDate.of(2026, 11, 11)).drafts());
        assertThrows(
                ResponseStatusException.class,
                () -> draftService.drafts(client, second.id(), null, null, 0, 10));
        assertThrows(
                ResponseStatusException.class,
                () -> draftService.dashboard(b, first.id(), LocalDate.of(2026, 11, 11)));
    }

    @Test
    void rejectsInvalidPaginationAndInvertedPeriod() throws Exception {
        mvc.perform(get("/api/drafts?page=-1").header("Authorization", basic))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/drafts?size=101").header("Authorization", basic))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/drafts?from=2026-11-11&to=2026-01-01").header("Authorization", basic))
                .andExpect(status().isBadRequest());
    }
}
