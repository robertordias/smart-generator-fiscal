package br.com.fiscal.dto.response;

import java.util.List;

public record IssuerImportResponse(
        int total,
        int ready,
        int imported,
        int skipped,
        int invalid,
        List<IssuerImportRowResponse> rows) {}
