package br.com.fiscal.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DraftResponse(
        UUID id,
        UUID issuerId,
        LocalDate competence,
        BigDecimal amount,
        String status,
        DraftSnapshotResponse snapshot) {}
