package br.com.fiscal.repository;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class MembershipRepository {
    public record Grant(
            UUID userId,
            UUID tenant,
            UUID company,
            String role,
            String permissions,
            boolean allCompanies) {}

    private final JdbcOperations db;

    public MembershipRepository(JdbcOperations db) {
        this.db = db;
    }

    public Optional<UUID> userId(String email) {
        return db
                .queryForList(
                        "SELECT id FROM app_user WHERE email=? AND active=TRUE", UUID.class, email)
                .stream()
                .findFirst();
    }

    public boolean hasMembershipHistory(UUID user, UUID tenant) {
        return db.queryForObject(
                        "SELECT (SELECT count(*) FROM office_membership WHERE user_id=? AND"
                                + " tenant_id=?) + (SELECT count(*) FROM company_membership WHERE"
                                + " user_id=? AND tenant_id=?)",
                        Integer.class,
                        user,
                        tenant,
                        user,
                        tenant)
                > 0;
    }

    public List<Grant> grants(UUID user, UUID tenant) {
        var result =
                new ArrayList<>(
                        db.query(
                                "SELECT * FROM office_membership WHERE user_id=? AND tenant_id=?"
                                        + " AND active=TRUE",
                                (r, n) ->
                                        new Grant(
                                                user,
                                                tenant,
                                                null,
                                                r.getString("role"),
                                                r.getString("permissions_json"),
                                                r.getBoolean("all_companies")),
                                user,
                                tenant));
        result.addAll(
                db.query(
                        "SELECT * FROM company_membership WHERE user_id=? AND tenant_id=? AND"
                                + " active=TRUE ORDER BY issuer_id",
                        (r, n) ->
                                new Grant(
                                        user,
                                        tenant,
                                        r.getObject("issuer_id", UUID.class),
                                        r.getString("role"),
                                        r.getString("permissions_json"),
                                        false),
                        user,
                        tenant));
        return result;
    }

    public void grantOffice(UUID user, UUID tenant, String role) {
        db.update(
                "INSERT INTO office_membership(user_id,tenant_id,role,all_companies)"
                        + " VALUES(?,?,?,TRUE)",
                user,
                tenant,
                role);
    }

    public void grantCompany(UUID user, UUID tenant, UUID company, String role) {
        db.update(
                "INSERT INTO company_membership(user_id,tenant_id,issuer_id,role,permissions_json)"
                        + " VALUES(?,?,?,?,'[\"audit:read\"]')",
                user,
                tenant,
                company,
                role);
    }

    public Optional<String> emailForSubject(String issuer, String subject) {
        return db
                .queryForList(
                        "SELECT u.email FROM oidc_identity i JOIN app_user u ON u.id=i.user_id"
                                + " WHERE i.issuer=? AND i.subject=? AND u.active=TRUE",
                        String.class,
                        issuer,
                        subject)
                .stream()
                .findFirst();
    }

    public void bind(String issuer, String subject, UUID user) {
        db.update(
                "INSERT INTO oidc_identity(issuer,subject,user_id) VALUES(?,?,?)",
                issuer,
                subject,
                user);
    }

    public boolean companyExists(UUID tenant, UUID company) {
        return db.queryForObject(
                        "SELECT COUNT(*) FROM issuer WHERE tenant_id=? AND id=?",
                        Integer.class,
                        tenant,
                        company)
                > 0;
    }

    public boolean userBelongs(UUID tenant, UUID user) {
        return db.queryForObject(
                        "SELECT COUNT(*) FROM app_user WHERE tenant_id=? AND id=?",
                        Integer.class,
                        tenant,
                        user)
                > 0;
    }

    public void revoke(UUID user, UUID tenant, UUID company) {
        if (company == null)
            db.update(
                    "UPDATE office_membership SET active=FALSE WHERE user_id=? AND tenant_id=?",
                    user,
                    tenant);
        else
            db.update(
                    "UPDATE company_membership SET active=FALSE WHERE user_id=? AND tenant_id=? AND"
                            + " issuer_id=?",
                    user,
                    tenant,
                    company);
    }

    public void upsert(UUID user, UUID tenant, UUID company, String role, String permissions) {
        if (company == null) {
            if (db.update(
                            "UPDATE office_membership SET role=?,permissions_json=?,active=TRUE"
                                    + " WHERE user_id=? AND tenant_id=?",
                            role,
                            permissions,
                            user,
                            tenant)
                    == 0)
                db.update(
                        "INSERT INTO"
                            + " office_membership(user_id,tenant_id,role,permissions_json,all_companies)"
                            + " VALUES(?,?,?,?,TRUE)",
                        user,
                        tenant,
                        role,
                        permissions);
        } else if (db.update(
                        "UPDATE company_membership SET role=?,permissions_json=?,active=TRUE WHERE"
                                + " user_id=? AND tenant_id=? AND issuer_id=?",
                        role,
                        permissions,
                        user,
                        tenant,
                        company)
                == 0)
            db.update(
                    "INSERT INTO"
                        + " company_membership(user_id,tenant_id,issuer_id,role,permissions_json)"
                        + " VALUES(?,?,?,?,?)",
                    user,
                    tenant,
                    company,
                    role,
                    permissions);
    }
}
