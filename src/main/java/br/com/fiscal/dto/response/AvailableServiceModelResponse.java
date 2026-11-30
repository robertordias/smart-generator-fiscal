package br.com.fiscal.dto.response;

public record AvailableServiceModelResponse(
        String name,
        String description,
        int version,
        String nationalService,
        String municipalServiceCode,
        String nbs,
        boolean issWithheld) {}
