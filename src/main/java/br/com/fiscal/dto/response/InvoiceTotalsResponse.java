package br.com.fiscal.dto.response;

import java.math.BigDecimal;
import java.util.Map;

public record InvoiceTotalsResponse(
        BigDecimal gross,
        BigDecimal discount,
        Map<String, BigDecimal> retentions,
        BigDecimal retained,
        BigDecimal estimatedNet) {}
