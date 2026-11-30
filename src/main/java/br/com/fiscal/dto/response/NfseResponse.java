package br.com.fiscal.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record NfseResponse(
        UUID id,
        UUID issuerId,
        UUID draftId,
        String environment,
        String dpsId,
        String series,
        long dpsNumber,
        String status,
        String accessKey,
        String officialNumber,
        String lastCode,
        String lastMessage,
        boolean retryAllowed,
        OffsetDateTime createdAt,
        BigDecimal amount,
        LocalDate competence,
        String consultationUrl) {}
