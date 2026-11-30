package br.com.fiscal.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceDetailsResponse(
        RecipientResponse recipient,
        List<ServiceItemResponse> items,
        String paymentMethod,
        LocalDate dueDate,
        BigDecimal unconditionalDiscount,
        BigDecimal conditionalDiscount,
        String complement,
        TaxesResponse taxes,
        ApproximateTaxesResponse approximation,
        String serviceMunicipality,
        String municipalServiceCode) {}
