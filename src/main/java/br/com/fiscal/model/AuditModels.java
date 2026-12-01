package br.com.fiscal.model;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class AuditModels {
    private AuditModels() {}

    public record RequestEvent(
            UUID requestId,
            AuthModels.Account actor,
            UUID resourceId,
            String method,
            String route,
            int status,
            long durationMs,
            String sourceIp) {
        public RequestEvent(
                UUID requestId,
                AuthModels.Account actor,
                UUID resourceId,
                String method,
                String route,
                int status,
                long durationMs) {
            this(requestId, actor, resourceId, method, route, status, durationMs, null);
        }
    }

    public record Event(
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

    public record Report(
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
            List<Event> events) {}
}
