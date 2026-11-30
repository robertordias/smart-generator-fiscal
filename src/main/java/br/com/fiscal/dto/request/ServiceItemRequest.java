package br.com.fiscal.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ServiceItemRequest(
        @NotNull @DecimalMin("0.0001") @Digits(integer = 9, fraction = 4) BigDecimal quantity,
        @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal unitPrice) {}
