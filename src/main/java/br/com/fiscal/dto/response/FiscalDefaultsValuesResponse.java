package br.com.fiscal.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FiscalDefaultsValuesResponse(
        LocalDate effectiveFrom,
        String lc116,
        String nationalService,
        String cnae,
        String description,
        BigDecimal issRate,
        BigDecimal irrfRate,
        BigDecimal pisRate,
        BigDecimal cofinsRate,
        BigDecimal csllRate,
        BigDecimal inssRate,
        Boolean issWithheld,
        String variantName,
        String nbs) {}
