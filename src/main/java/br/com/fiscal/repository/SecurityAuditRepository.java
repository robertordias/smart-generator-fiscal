package br.com.fiscal.repository;

import br.com.fiscal.model.AuditModels.RequestEvent;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class SecurityAuditRepository {
    private final JdbcOperations db;

    public SecurityAuditRepository(JdbcOperations db) {
        this.db = db;
    }

    public void insert(RequestEvent event) {
        var actor = event.actor();
        UUID tenant = actor == null ? null : actor.tenant();
        String name = actor == null ? null : actor.username();
        db.update(
                "INSERT INTO"
                    + " security_audit(id,request_id,tenant_id,issuer_id,actor_user_id,actor,actor_role,resource_id,http_method,route,http_status,outcome,duration_ms,source_ip)"
                    + " VALUES(?,?,?,?,(SELECT id FROM app_user WHERE tenant_id=? AND"
                    + " email=?),?,?,?,?,?,?,?,?,?)",
                UUID.randomUUID(),
                event.requestId(),
                tenant,
                actor == null ? null : actor.issuer(),
                tenant,
                name,
                name,
                actor == null ? null : actor.securityRole(),
                event.resourceId(),
                event.method(),
                event.route(),
                event.status(),
                event.status() < 400 ? "SUCCESS" : event.status() < 500 ? "REJECTED" : "FAILED",
                event.durationMs(),
                event.sourceIp());
    }
}
