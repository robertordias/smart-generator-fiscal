package br.com.fiscal.model;

import br.com.fiscal.domain.InvoiceForm;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class ClientEmissionModels {
    private ClientEmissionModels() {}

    public record Model(
            @NotBlank @Size(max = 120) String variantName,
            @NotNull @Pattern(regexp = "[0-9]{3}|") String municipalServiceCode,
            @NotNull @Pattern(regexp = "[0-9]{7}|") String serviceMunicipality,
            @Pattern(regexp = "00|01|02|04|05|06|07|08|09|49|99") String pisCofinsCst,
            @NotNull @Valid InvoiceForm.Approximation approximation) {}

    public record Settings(
            @Min(0) int version,
            boolean enabled,
            @NotNull @Size(max = 30) List<@NotNull @Valid Model> models) {}

    public record AvailableModel(
            String name,
            String description,
            int version,
            String nationalService,
            String municipalServiceCode,
            String nbs,
            boolean issWithheld) {}

    public record Setup(
            FiscalModels.Issuer issuer,
            boolean enabled,
            int version,
            String environment,
            List<AvailableModel> models) {}

    public record Input(
            @NotNull LocalDate competence,
            @NotBlank @Size(max = 120) String model,
            @Min(1) int settingsVersion,
            @NotNull UUID recipientId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            @Size(max = 600) String complement) {}

    public record NewUser(
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(min = 8, max = 72) String password) {
        @Override
        public String toString() {
            return "NewUser[email=" + email + ", password=[PROTECTED]]";
        }
    }

    public record ClientUser(UUID id, String email, String name, boolean active) {}

    public record AccessLink(String url, boolean requiresLogin) {}
}
