package br.com.fiscal.dto.response;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public record NfseAuditResponse(
        UUID documentId,
        UUID issuerId,
        UUID draftId,
        String environment,
        OffsetDateTime createdAt,
        String createdBy,
        OffsetDateTime firstTransmittedAt,
        String transmittedBy,
        UUID transmittedUserId,
        OffsetDateTime authorizedAt,
        String status,
        BigDecimal amount,
        LocalDate competence,
        String series,
        long dpsNumber,
        String officialNumber,
        List<NfseAuditEventResponse> events) {}
