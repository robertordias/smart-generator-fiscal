package br.com.fiscal.dto.response;

import java.math.BigDecimal;

public record ApproximateTaxesResponse(
        String mode,
        BigDecimal simples,
        BigDecimal federal,
        BigDecimal state,
        BigDecimal municipal) {}
