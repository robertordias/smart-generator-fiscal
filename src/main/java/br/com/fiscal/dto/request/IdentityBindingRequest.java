package br.com.fiscal.dto.request;

import jakarta.validation.constraints.*;

public record IdentityBindingRequest(@NotBlank @Size(max = 255) String subject) {}
