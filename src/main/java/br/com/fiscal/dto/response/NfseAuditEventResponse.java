package br.com.fiscal.dto.response;

import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;

public record NfseAuditEventResponse(
        UUID id,
        OffsetDateTime occurredAt,
        String actor,
        UUID actorUserId,
        String actorRole,
        UUID requestId,
        String operation,
        String outcome,
        String responseCode,
        String message,
        UUID issuerId,
        String environment,
        BigDecimal amount,
        LocalDate competence,
        String officialNumber) {}
