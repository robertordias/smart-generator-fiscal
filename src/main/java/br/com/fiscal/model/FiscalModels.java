package br.com.fiscal.model;

import br.com.fiscal.domain.InvoiceForm;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class FiscalModels {
    private FiscalModels() {}

    public record IssuerInput(
            @NotBlank @Pattern(regexp = "[0-9]{14}") String cnpj,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Pattern(regexp = "[0-9]{7}") String municipality) {}

    public record Issuer(UUID id, String cnpj, String name, String municipality) {}

    public record DefaultsInput(
            @NotNull LocalDate effectiveFrom,
            @NotBlank @Pattern(regexp = "[0-9]{2}\\.[0-9]{2}") String lc116,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String nationalService,
            @NotBlank @Pattern(regexp = "[0-9]{7}") String cnae,
            @NotBlank @Size(max = 2000) String description,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
                    BigDecimal issRate,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
                    BigDecimal irrfRate,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
                    BigDecimal pisRate,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
                    BigDecimal cofinsRate,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
                    BigDecimal csllRate,
            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 4)
                    BigDecimal inssRate,
            @NotNull Boolean issWithheld,
            @NotBlank @Size(max = 120) String variantName,
            @Pattern(regexp = "[0-9]{9}|") String nbs) {
        public DefaultsInput {
            variantName = variantName == null ? "Padrão" : variantName.strip();
            nbs = nbs == null ? "" : nbs;
        }

        public DefaultsInput(
                LocalDate effectiveFrom,
                String lc116,
                String nationalService,
                String cnae,
                String description,
                BigDecimal issRate,
                BigDecimal irrfRate,
                BigDecimal pisRate,
                BigDecimal cofinsRate,
                BigDecimal csllRate,
                BigDecimal inssRate,
                Boolean issWithheld) {
            this(
                    effectiveFrom,
                    lc116,
                    nationalService,
                    cnae,
                    description,
                    issRate,
                    irrfRate,
                    pisRate,
                    cofinsRate,
                    csllRate,
                    inssRate,
                    issWithheld,
                    "Padrão",
                    "");
        }
    }

    public record FiscalDefaults(UUID id, int version, DefaultsInput values) {}

    public record DraftInput(
            @NotNull UUID issuerId,
            @NotNull LocalDate competence,
            @NotNull @DecimalMin("0.01") @Digits(integer = 16, fraction = 2) BigDecimal amount,
            @Size(min = 1, max = 2000) String description,
            @Size(max = 300) String overrideReason,
            @NotBlank @Size(max = 120) String variantName,
            @Valid InvoiceForm.Details commercial) {
        public DraftInput {
            variantName = variantName == null ? "Padrão" : variantName.strip();
        }

        public DraftInput(
                UUID issuerId,
                LocalDate competence,
                BigDecimal amount,
                String description,
                String overrideReason,
                String variantName) {
            this(issuerId, competence, amount, description, overrideReason, variantName, null);
        }

        public DraftInput(
                UUID issuerId,
                LocalDate competence,
                BigDecimal amount,
                String description,
                String overrideReason) {
            this(issuerId, competence, amount, description, overrideReason, "Padrão", null);
        }
    }

    public record Snapshot(
            FiscalDefaults defaults,
            String description,
            String descriptionOrigin,
            String overrideReason,
            String actor,
            InvoiceForm.Details commercial,
            InvoiceForm.Totals totals,
            FiscalDefaults sourceDefaults) {
        public Snapshot(
                FiscalDefaults defaults,
                String description,
                String descriptionOrigin,
                String overrideReason,
                String actor) {
            this(defaults, description, descriptionOrigin, overrideReason, actor, null, null, null);
        }
    }

    public record Draft(
            UUID id,
            UUID issuerId,
            LocalDate competence,
            BigDecimal amount,
            String status,
            Snapshot snapshot) {}

    public record DraftPage(List<Draft> items, long total, int page, int size) {}

    public record Dashboard(
            long companies,
            long drafts,
            BigDecimal draftAmount,
            long monthDrafts,
            BigDecimal monthAmount) {}

    public record SavedRecipient(UUID id, NfseModels.Recipient values) {}

    public record RecipientCatalog(UUID id, NfseModels.Recipient values, List<UUID> issuerIds) {}

    public record RecipientLinks(@NotEmpty @Size(max = 100) List<@NotNull UUID> issuerIds) {}
}
