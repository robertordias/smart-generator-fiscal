package br.com.fiscal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClientServiceModelRequest(
        @NotBlank @Size(max = 120) String variantName,
        @NotNull @Pattern(regexp = "[0-9]{3}|") String municipalServiceCode,
        @NotNull @Pattern(regexp = "[0-9]{7}|") String serviceMunicipality,
        @Pattern(regexp = "00|01|02|04|05|06|07|08|09|49|99") String pisCofinsCst,
        @NotNull @Valid ApproximateTaxesRequest approximation) {}
