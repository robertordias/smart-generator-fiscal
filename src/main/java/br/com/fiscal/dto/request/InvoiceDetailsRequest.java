package br.com.fiscal.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceDetailsRequest(
        @NotNull @Valid SaveRecipientRequest recipient,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid ServiceItemRequest> items,
        @NotBlank @Pattern(regexp = "NONE|PIX|CASH|TRANSFER|CREDIT|DEBIT|OTHER")
                String paymentMethod,
        LocalDate dueDate,
        @NotNull @DecimalMin("0") @Digits(integer = 15, fraction = 2)
                BigDecimal unconditionalDiscount,
        @NotNull @DecimalMin("0") @Digits(integer = 15, fraction = 2)
                BigDecimal conditionalDiscount,
        @Size(max = 1700) String complement,
        @NotNull @Valid TaxesRequest taxes,
        @Valid ApproximateTaxesRequest approximation,
        @Pattern(regexp = "[0-9]{7}|") String serviceMunicipality,
        @Pattern(regexp = "[0-9]{3}|") String municipalServiceCode) {}
