package br.com.fiscal.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ConfirmIssuerRequest(@NotBlank String confirmIssuerTaxId) {}
