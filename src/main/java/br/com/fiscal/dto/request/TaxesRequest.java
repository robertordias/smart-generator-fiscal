package br.com.fiscal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record TaxesRequest(
        @NotNull @Valid TaxRequest iss,
        @NotNull @Valid TaxRequest pis,
        @NotNull @Valid TaxRequest cofins,
        @NotNull @Valid TaxRequest csll,
        @NotNull @Valid TaxRequest irrf,
        @NotNull @Valid TaxRequest inss,
        @Pattern(regexp = "00|01|02|04|05|06|07|08|09|49|99") String pisCofinsCst) {}
