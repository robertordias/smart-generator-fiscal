package br.com.fiscal.dto.response;

public record ClientServiceModelResponse(
        String variantName,
        String municipalServiceCode,
        String serviceMunicipality,
        String pisCofinsCst,
        ApproximateTaxesResponse approximation) {}
