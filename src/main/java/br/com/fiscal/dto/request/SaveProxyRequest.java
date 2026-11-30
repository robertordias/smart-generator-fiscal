package br.com.fiscal.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record SaveProxyRequest(
        @NotNull UUID certificateId,
        @NotBlank @Size(max = 200) String reference,
        LocalDate validFrom,
        LocalDate validTo,
        boolean canIssue,
        boolean canQuery,
        boolean canCancel,
        boolean active) {}
