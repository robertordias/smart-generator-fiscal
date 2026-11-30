package br.com.fiscal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateDraftRequest(
        @NotNull UUID issuerId,
        @NotNull LocalDate competence,
        @NotNull @DecimalMin("0.01") @Digits(integer = 16, fraction = 2) BigDecimal amount,
        @Size(min = 1, max = 2000) String description,
        @Size(max = 300) String overrideReason,
        @NotBlank @Size(max = 120) String variantName,
        @Valid InvoiceDetailsRequest commercial) {

    public CreateDraftRequest {
        variantName = variantName == null ? "Padrão" : variantName.strip();
    }

    public CreateDraftRequest(
            UUID issuerId,
            LocalDate competence,
            BigDecimal amount,
            String description,
            String overrideReason,
            String variantName) {
        this(issuerId, competence, amount, description, overrideReason, variantName, null);
    }

    public CreateDraftRequest(
            UUID issuerId,
            LocalDate competence,
            BigDecimal amount,
            String description,
            String overrideReason) {
        this(issuerId, competence, amount, description, overrideReason, "Padrão", null);
    }
}
