package br.com.fiscal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateIssuerRequest(
        @NotBlank @Pattern(regexp = "[0-9]{14}") String cnpj,
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Pattern(regexp = "[0-9]{7}") String municipality) {}
