package br.com.fiscal.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ProxyResponse(
        UUID issuerId,
        UUID certificateId,
        String reference,
        LocalDate validFrom,
        LocalDate validTo,
        boolean canIssue,
        boolean canQuery,
        boolean canCancel,
        boolean active,
        String verificationStatus,
        OffsetDateTime verifiedAt) {}
