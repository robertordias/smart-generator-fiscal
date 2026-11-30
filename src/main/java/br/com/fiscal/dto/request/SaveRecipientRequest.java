package br.com.fiscal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveRecipientRequest(
        @NotBlank @Pattern(regexp = "[0-9]{11}|[0-9]{14}") String taxId,
        @NotBlank @Size(max = 150) String name,
        @Email @Size(max = 80) String email,
        @Valid AddressRequest address) {}
