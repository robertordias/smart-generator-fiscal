package br.com.fiscal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank @Pattern(regexp = "[0-9]{7}") String municipality,
        @NotBlank @Pattern(regexp = "[0-9]{8}") String zip,
        @NotBlank @Size(max = 255) String street,
        @NotBlank @Size(max = 60) String number,
        @NotBlank @Size(max = 60) String neighborhood) {}
