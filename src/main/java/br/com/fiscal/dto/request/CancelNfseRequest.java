package br.com.fiscal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CancelNfseRequest(
        @NotBlank @Pattern(regexp = "1|2|9") String reasonCode,
        @NotBlank @Size(min = 15, max = 255) String reason,
        @NotBlank String confirmIssuerTaxId) {}
