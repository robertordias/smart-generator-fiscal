package br.com.fiscal.repository;

import static br.com.fiscal.model.CertificateModels.*;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.time.*;
import java.util.*;

@Repository
public class CertificateRepository {
    private final JdbcOperations db;

    public CertificateRepository(JdbcOperations db) {
        this.db = db;
    }

    public List<br.com.fiscal.model.CertificateModels.Metadata> list(UUID tenant) {
        return db.query(
                "SELECT * FROM fiscal_certificate WHERE tenant_id=? ORDER BY created_at DESC",
                (r, n) ->
                        new Metadata(
                                r.getObject("id", UUID.class),
                                r.getString("label"),
                                r.getString("holder_tax_id"),
                                r.getString("fingerprint"),
                                r.getObject("expires_at", OffsetDateTime.class),
                                r.getString("status")),
                tenant);
    }

    public int insert(
            UUID id,
            UUID tenant,
            String label,
            String holder,
            String fingerprint,
            OffsetDateTime expires,
            byte[] encrypted,
            byte[] encryptedPassword,
            String version) {
        return db.update(
                "INSERT INTO"
                    + " fiscal_certificate(id,tenant_id,label,holder_tax_id,fingerprint,expires_at,encrypted_pfx,encrypted_password,status,key_version)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,?)",
                id,
                tenant,
                label,
                holder,
                fingerprint,
                expires,
                encrypted,
                encryptedPassword,
                "ACTIVE",
                version);
    }

    public List<Map<String, Object>> findActive(UUID tenant, UUID id) {
        return db.queryForList(
                "SELECT * FROM fiscal_certificate WHERE tenant_id=? AND id=? AND status='ACTIVE'",
                tenant,
                id);
    }

    public int revoke(UUID tenant, UUID id) {
        return db.update(
                "UPDATE fiscal_certificate SET status='REVOKED' WHERE tenant_id=? AND id=?",
                tenant,
                id);
    }

    public List<Map<String, Object>> lockActive(UUID tenant, UUID id) {
        return db.queryForList(
                "SELECT * FROM fiscal_certificate WHERE tenant_id=? AND id=? AND status='ACTIVE'"
                        + " FOR UPDATE",
                tenant,
                id);
    }

    public void rotate(UUID tenant, UUID id, byte[] encrypted, byte[] password, String version) {
        db.update(
                "UPDATE fiscal_certificate SET encrypted_pfx=?,encrypted_password=?,key_version=?"
                        + " WHERE tenant_id=? AND id=?",
                encrypted,
                password,
                version,
                tenant,
                id);
    }
}
