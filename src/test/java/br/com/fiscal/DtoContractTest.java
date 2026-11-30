package br.com.fiscal;

import static br.com.fiscal.dto.mapper.DtoMapper.*;

import static org.junit.jupiter.api.Assertions.*;

import br.com.fiscal.domain.InvoiceForm;
import br.com.fiscal.dto.request.*;
import br.com.fiscal.dto.response.*;
import br.com.fiscal.model.FiscalModels;
import br.com.fiscal.model.NfseModels;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.Validation;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Tag("unit")
class DtoContractTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    private FiscalModels.DraftInput input() {
        var value = new BigDecimal("100.00");
        var recipient =
                new NfseModels.Recipient(
                        "11222333000181",
                        "Tomador",
                        "tomador@example.test",
                        new NfseModels.Address(
                                "3550308", "01312000", "Rua de teste", "40", "Centro"));
        var tax = new InvoiceForm.Tax(false, BigDecimal.ZERO, value);
        var details =
                new InvoiceForm.Details(
                        recipient,
                        List.of(new InvoiceForm.Item(BigDecimal.ONE, value)),
                        "NONE",
                        null,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        new InvoiceForm.Taxes(tax, tax, tax, tax, tax, tax, "00"),
                        new InvoiceForm.Approximation("NONE", null, null, null, null),
                        "3550308",
                        "001");
        return new FiscalModels.DraftInput(
                UUID.randomUUID(),
                LocalDate.of(2026, 11, 30),
                value,
                "Descrição",
                null,
                "Padrão",
                details);
    }

    @Test
    void requestMappingPreservesNestedCommercialDataAndValidationPaths() throws Exception {
        var original = input();
        var tree = json.valueToTree(original);
        var request = json.readValue(json.writeValueAsBytes(original), CreateDraftRequest.class);
        assertEquals(original, toModel(request));
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertTrue(factory.getValidator().validate(request).isEmpty());
            ((com.fasterxml.jackson.databind.node.ObjectNode)
                            tree.path("commercial").path("recipient").path("address"))
                    .put("zip", "123");
            var invalid = json.treeToValue(tree, CreateDraftRequest.class);
            assertTrue(
                    factory.getValidator().validate(invalid).stream()
                            .anyMatch(
                                    v ->
                                            v.getPropertyPath()
                                                    .toString()
                                                    .equals("commercial.recipient.address.zip")));
        }
    }

    @Test
    void responseMappingPreservesSnapshotJsonIncludingOptionalFields() {
        var input = input();
        var zero = BigDecimal.ZERO;
        var values =
                new FiscalModels.DefaultsInput(
                        input.competence(),
                        "10.01",
                        "100104",
                        "6622300",
                        "Descrição",
                        zero,
                        zero,
                        zero,
                        zero,
                        zero,
                        zero,
                        false);
        var defaults = new FiscalModels.FiscalDefaults(UUID.randomUUID(), 3, values);
        var snapshot =
                new FiscalModels.Snapshot(
                        defaults,
                        "Descrição",
                        "ISSUER_DEFAULT",
                        null,
                        "contador@example.test",
                        input.commercial(),
                        InvoiceForm.calculate(input.commercial()),
                        null);
        var draft =
                new FiscalModels.Draft(
                        UUID.randomUUID(),
                        input.issuerId(),
                        input.competence(),
                        input.amount(),
                        "DRAFT",
                        snapshot);
        var response = toResponse(draft);
        assertEquals(json.valueToTree(draft), json.valueToTree(response));
        assertEquals("6622300", response.snapshot().defaults().values().cnae());
        assertNull(response.snapshot().sourceDefaults());
    }

    @Test
    void dtoDefaultsAndSensitiveLoggingKeepExistingBehavior() throws Exception {
        var request =
                json.readValue(
                        "{\"issuerId\":\"00000000-0000-0000-0000-000000000001\",\"competence\":\"2026-11-30\",\"amount\":100}",
                        CreateDraftRequest.class);
        assertEquals("Padrão", request.variantName());
        assertEquals("Padrão", toModel(request).variantName());
        String secret = "test-secret-value";
        assertFalse(new LoginRequest("user@example.test", secret).toString().contains(secret));
        assertFalse(
                new CreateClientUserRequest("user@example.test", "Pessoa", secret)
                        .toString()
                        .contains(secret));
        assertFalse(
                new ImportCertificateRequest("A1", "11222333000181", "test-base64", secret)
                        .toString()
                        .contains(secret));
        assertEquals(
                json.readTree("{\"error\":\"Falha\"}"),
                json.valueToTree(new ErrorResponse("Falha")));
    }
}
