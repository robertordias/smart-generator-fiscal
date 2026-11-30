package br.com.fiscal.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveNfseProfileRequest(
        @NotBlank @Pattern(regexp = "[123]") String simplesOption,
        @Pattern(regexp = "[123]|") String simplesAssessment,
        @NotBlank @Pattern(regexp = "[0-6]|9") String specialRegime,
        @Size(max = 15) String municipalRegistration,
        @NotBlank @Pattern(regexp = "[0-9]{1,5}") String series,
        @Min(0) @Max(999999999999998L) long lastDpsNumber) {}
