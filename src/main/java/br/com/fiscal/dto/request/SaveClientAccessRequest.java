package br.com.fiscal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SaveClientAccessRequest(
        @Min(0) int version,
        boolean enabled,
        @NotNull @Size(max = 30) List<@NotNull @Valid ClientServiceModelRequest> models) {}
