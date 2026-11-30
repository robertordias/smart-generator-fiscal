package br.com.fiscal.dto.response;

public record TaxesResponse(
        TaxResponse iss,
        TaxResponse pis,
        TaxResponse cofins,
        TaxResponse csll,
        TaxResponse irrf,
        TaxResponse inss,
        String pisCofinsCst) {}
