package br.com.fiscal.repository;

import static br.com.fiscal.model.ClientEmissionModels.*;

import br.com.fiscal.model.AuthModels;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class UserRepository {
    private final JdbcOperations db;

    public UserRepository(JdbcOperations db) {
        this.db = db;
    }

    public long count() {
        return db.queryForObject("SELECT COUNT(*) FROM app_user", Long.class);
    }

    public void insertManager(
            UUID id, UUID tenant, String email, String name, String passwordHash) {
        db.update(
                "INSERT INTO app_user(id,tenant_id,email,display_name,password_hash,role,active)"
                        + " VALUES(?,?,?,?,?,'GESTOR',TRUE)",
                id,
                tenant,
                email,
                name,
                passwordHash);
        db.update(
                "INSERT INTO office_membership(user_id,tenant_id,role,all_companies)"
                        + " VALUES(?,?,'ADMIN',TRUE)",
                id,
                tenant);
    }

    public Optional<AuthModels.Account> activeByEmail(String email) {
        return db
                .query(
                        "SELECT * FROM app_user WHERE email=? AND active=TRUE",
                        (r, n) ->
                                new AuthModels.Account(
                                        r.getString("email"),
                                        r.getString("password_hash"),
                                        r.getObject("tenant_id", UUID.class),
                                        r.getObject("issuer_id", UUID.class),
                                        r.getString("role"),
                                        r.getString("display_name")),
                        email)
                .stream()
                .findFirst();
    }

    public List<ClientUser> users(UUID tenant, UUID id) {
        return db.query(
                "SELECT id,email,display_name,active FROM app_user WHERE tenant_id=? AND"
                        + " issuer_id=? AND role='CLIENTE' ORDER BY display_name",
                (r, n) ->
                        new ClientUser(
                                r.getObject(1, UUID.class),
                                r.getString(2),
                                r.getString(3),
                                r.getBoolean(4)),
                tenant,
                id);
    }

    public int insertUser(
            UUID userId, UUID tenant, UUID id, String email, String name, String passwordHash) {
        int count =
                db.update(
                        "INSERT INTO"
                            + " app_user(id,tenant_id,issuer_id,email,display_name,password_hash,role,active)"
                            + " VALUES(?,?,?,?,?,?,'CLIENTE',TRUE)",
                        userId,
                        tenant,
                        id,
                        email,
                        name,
                        passwordHash);
        db.update(
                "INSERT INTO company_membership(user_id,tenant_id,issuer_id,role,permissions_json)"
                        + " VALUES(?,?,?,'OPERATOR','[\"audit:read\"]')",
                userId,
                tenant,
                id);
        return count;
    }
}
