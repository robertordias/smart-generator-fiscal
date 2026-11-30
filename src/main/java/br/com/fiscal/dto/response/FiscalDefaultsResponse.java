package br.com.fiscal.dto.response;

import java.util.UUID;

public record FiscalDefaultsResponse(UUID id, int version, FiscalDefaultsValuesResponse values) {}
