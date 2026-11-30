package br.com.fiscal.dto.response;

import java.math.BigDecimal;

public record ServiceItemResponse(BigDecimal quantity, BigDecimal unitPrice) {}
