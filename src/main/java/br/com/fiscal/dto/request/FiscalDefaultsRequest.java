package br.com.fiscal.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FiscalDefaultsRequest(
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

    public FiscalDefaultsRequest {
        variantName = variantName == null ? "Padrão" : variantName.strip();
        nbs = nbs == null ? "" : nbs;
    }

    public FiscalDefaultsRequest(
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
