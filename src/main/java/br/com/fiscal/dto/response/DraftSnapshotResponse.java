package br.com.fiscal.dto.response;

public record DraftSnapshotResponse(
        FiscalDefaultsResponse defaults,
        String description,
        String descriptionOrigin,
        String overrideReason,
        String actor,
        InvoiceDetailsResponse commercial,
        InvoiceTotalsResponse totals,
        FiscalDefaultsResponse sourceDefaults) {}
