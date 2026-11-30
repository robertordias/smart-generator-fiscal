package br.com.fiscal.infrastructure;

import br.com.fiscal.model.AuthModels;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/** Allowlisted metadata only: no email, tax IDs, payloads, headers, URLs, or exception messages. */
public final class AuditLog {
    private static final Logger log = LoggerFactory.getLogger("fiscal.audit");

    private AuditLog() {}

    public static String actorReference(AuthModels.Account actor) {
        if (actor == null) return "anonymous";
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(
                                            (actor.tenant() + ":" + actor.username())
                                                    .getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static void request(
            UUID requestId,
            AuthModels.Account actor,
            UUID resourceId,
            String method,
            String route,
            int status,
            long duration) {
        log.info(
                "event=HTTP_REQUEST requestId={} actorRef={} tenantId={} issuerId={} resourceId={}"
                        + " method={} route={} status={} durationMs={}",
                requestId,
                actorReference(actor),
                actor == null ? null : actor.tenant(),
                actor == null ? null : actor.issuer(),
                resourceId,
                method,
                route,
                status,
                duration);
    }

    public static void fiscal(
            UUID requestId,
            AuthModels.Account actor,
            UUID document,
            String operation,
            String outcome) {
        log.info(
                "event=NFSE_OPERATION requestId={} actorRef={} tenantId={} documentId={}"
                        + " operation={} outcome={}",
                requestId,
                actorReference(actor),
                actor.tenant(),
                document,
                operation,
                outcome);
    }

    public static void unavailable(UUID requestId) {
        log.error("event=AUDIT_WRITE_FAILED requestId={}", requestId);
    }
}
