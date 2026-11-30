package br.com.fiscal.dto.response;

import java.math.BigDecimal;

public record XmlExportSummaryResponse(
        long documents, long cancelled, BigDecimal documentAmount, int limit) {}
