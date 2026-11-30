package br.com.fiscal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ImportCertificateRequest(
        @NotBlank @Size(max = 120) String label,
        @NotBlank @Pattern(regexp = "[0-9]{11}|[0-9]{14}") String holderTaxId,
        @NotBlank @Size(max = 1400000) String pfxBase64,
        @NotNull @Size(max = 1024) String password) {

    @Override
    public String toString() {
        return "ImportCertificateRequest[PROTECTED]";
    }
}
