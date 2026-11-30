package br.com.fiscal.dto.response;

import java.math.BigDecimal;

public record TaxResponse(boolean enabled, BigDecimal rate, BigDecimal base) {}
