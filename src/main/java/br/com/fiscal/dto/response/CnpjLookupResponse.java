package br.com.fiscal.dto.response;

import java.time.Instant;

public record CnpjLookupResponse(
        String taxId,
        String name,
        String email,
        AddressResponse address,
        String source,
        Instant consultedAt) {}
