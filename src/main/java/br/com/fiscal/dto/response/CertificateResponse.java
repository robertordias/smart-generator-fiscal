package br.com.fiscal.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CertificateResponse(
        UUID id,
        String label,
        String holderTaxId,
        String fingerprint,
        OffsetDateTime expiresAt,
        String status) {}
